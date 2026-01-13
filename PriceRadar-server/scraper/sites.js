module.exports = {
    myntra: {
      match: /myntra\.com/,
      async scrape(page) {
        await page.waitForSelector('.pdp-price', { timeout: 5000 });
        await page.waitForSelector('.pdp-title', { timeout: 5000 });
        await page.waitForSelector('.pdp-name', { timeout: 5000 });

        let currentPrice = await page.$eval('.pdp-price', el => el.textContent.trim());
        currentPrice = currentPrice.replace(/[^\d]/g, ''); 
        currentPrice = parseFloat(currentPrice);

        const brand = await page.$eval('.pdp-title', el => el.textContent.trim());
        const name = await page.$eval('.pdp-name', el => el.textContent.trim());
        const fullTitle = `${brand} ${name}`;

        let imageUrl = '';
        try {
        imageUrl = await page.$eval('.image-grid-image', el => {
            const style = el.getAttribute('style');
            const urlMatch = style.match(/url\("(.+?)"\)/);
            return urlMatch ? urlMatch[1] : '';
        });
        } catch (e) {
        console.warn('Image not found');
        }
  
        return { currentPrice, title: fullTitle, imageUrl};
      }
    },
  
    amazon: {
      match: /amazon\./,
      async scrape(page) {
        await page.waitForSelector('.a-price-whole', { timeout: 5000 });
        await page.waitForSelector('#productTitle', { timeout: 5000 });

        let currentPrice = await page.$eval('.a-price-whole', el => el.textContent.trim());
        currentPrice = currentPrice.replace(/[^\d]/g, ''); 
        currentPrice = parseFloat(currentPrice);

        const title = await page.$eval('#productTitle', el => el.textContent.trim());

        let imageUrl = '';
        try {
        imageUrl = await page.$eval('#landingImage', el => {
          return el.getAttribute('data-old-hires') || el.src
        });
        } catch (e) {
        console.warn('Image not found');
        }
  
        return { currentPrice, title, imageUrl};
      }
    }
  };