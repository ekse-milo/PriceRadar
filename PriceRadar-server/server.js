const express = require('express');
const puppeteer = require('puppeteer');
const cron = require('node-cron');
require('dotenv').config();
const admin = require('firebase-admin');
const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT);
const { scrapePrice } = require('./scraper'); 

//Initialize Firebase Admin SDK
admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});
const db = admin.firestore();

const app = express();
const PORT = process.env.PORT || 3000;

//Run every 15 minutes
cron.schedule('*/15 * * * *', async () => {
  console.log('Running scheduled price update...');
  await updateAllProductPrices();
});

async function updateAllProductPrices() {
  const snapshot = await db.collection('products').get();
  if (snapshot.empty) {
    console.log('No products to update.');
    return;
  }

  const browser = await puppeteer.launch({
    args: ["--no-sandbox", "--disable-setuid-sandbox"]
  });  

  for (const doc of snapshot.docs) {
    const productData = doc.data();
    const { url } = productData;

    try {
      const page = await browser.newPage();
      await page.setViewport({ width: 1280, height: 800 });
      await page.setUserAgent(
        'Mozilla/5.0 (Windows NT 10.0; Win64; x64) ' +
        'AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
      );

      console.log(`Scraping ${doc.ref.id}`);
      await page.goto(url, { waitUntil: 'networkidle2', timeout: 0 });

      const oldPrice = productData.currentPrice || Infinity;
      const { currentPrice, title, imageUrl } = await scrapePrice(url, page);
      const priceDropped = currentPrice < oldPrice;

      const timestamp = admin.firestore.Timestamp.now(); 
      const priceEntry = { timestamp, price: currentPrice };

      // Update main product fields
      await doc.ref.update({ title, imageUrl, currentPrice });

      // Add price to priceHistory subcollection
      await doc.ref.collection('priceHistory').add(priceEntry);

      console.log(`Updated ${doc.ref.id} with price ₹${currentPrice}`);

      if (priceDropped) {
        console.log(`Price drop for ${doc.ref.id}! New Price: ₹${currentPrice}`);
        await notifyUsersIfPriceIsBelowThreshold(doc.ref.id, title, currentPrice);
      }
      
      await page.close();
    } catch (err) {
      console.error(`Failed to scrape ${doc.ref.id}:`, err);
    }
  }

  await browser.close();
  console.log('All products updated.');
}

async function notifyUsersIfPriceIsBelowThreshold(productId, title, currentPrice) {
  console.log(`Checking notification thresholds for product ${productId}...`);

  try {
    // Collection Group Query needed to search all "trackedProducts' subcollections across all users
    const trackingSnapshot = await db.collectionGroup('trackedProducts').get();

    if (trackingSnapshot.empty) {
      console.log('No users currently tracking this product.');
      return;
    }

    const notificationPromises = [];

    trackingSnapshot.forEach(doc => {
      if (doc.id !== productId) {
        return; // Skip if it's not the product that was just updated
      }
      
      const trackingData = doc.data();
      const notifyBelowPrice = trackingData.notifyBelowPrice;
            
      // The parent ID of the 'trackedProducts' document is the User's UID
      const userRef = doc.ref.parent.parent; 
      const uid = userRef.id; 

      if (currentPrice <= notifyBelowPrice) {
        console.log(`Triggering notification for user ${uid} for product ${productId}! Price ₹${currentPrice} < Threshold ₹${notifyBelowPrice}`);
        notificationPromises.push(sendPushNotification(uid, productId, title, currentPrice, notifyBelowPrice));
      }
    });

    // Wait for notification promises to resolve 
    await Promise.all(notificationPromises);
        
  } catch (error) {
    console.error(`Error checking notifications for ${productId}:`, error);
  }
}

async function sendPushNotification(uid, productId, title, currentPrice, notifyBelowPrice) {
  try {
    // Get the user's FCM token
    const tokenDoc = await db.collection('fcmTokens').doc(uid).get();

    if (!tokenDoc.exists || !tokenDoc.data().token) {
      console.log(`No FCM token found for user ${uid}. Notification skipped.`);
      return Promise.resolve(); 
    }

    const registrationToken = tokenDoc.data().token;

    // Notification payload
    const payload = {
      notification: {
        title: 'Price Drop Alert!',
        body: `${title} is now ₹${currentPrice}! (Target: ₹${notifyBelowPrice})`,
      },
      data: {
        // Needed for the notification to open the activity corresponding to the product
        productId: productId,
      },
      // Android specific configuration for click_action
      android: {
        notification: {
        clickAction: 'OPEN_PRODUCT_ACTIVITY', 
        },
      },
    };

    // Send the push notification
    const response = await admin.messaging().send({
      token: registrationToken,
      ...payload,
    });

    console.log(`Successfully sent message to ${uid}. Message ID: ${response}`);

    return Promise.resolve();

  } catch (error) {
    console.error(`Error sending message to ${uid}:`, error);
    return Promise.reject(error);
  }
}

app.get('/updatePrices', async (req, res) => {
  await updateAllProductPrices();
  res.json({ status: 'ok' });
});

app.get('/getPrice', async (req, res) => {
  const url = req.query.url;
  if (!url) return res.status(400).json({ error: 'Missing URL' });

  let browser;
  try {
    browser = await puppeteer.launch({
      args: ["--no-sandbox", "--disable-setuid-sandbox"]
    });    

    const page = await browser.newPage();
    await page.setViewport({ width: 1280, height: 800 });
    await page.setUserAgent(
      'Mozilla/5.0 (Windows NT 10.0; Win64; x64) ' +
      'AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
    );

    await page.goto(url, { waitUntil: 'networkidle2', timeout: 0 });

    const { currentPrice, title, imageUrl } = await scrapePrice(url, page);

    res.json({ currentPrice, title, imageUrl });

  } catch (err) {
    res.status(500).json({ error: err.toString() });
  } finally {
    if (browser) await browser.close();
  }
});

app.listen(PORT, () => console.log(`Server running on port ${PORT}`));