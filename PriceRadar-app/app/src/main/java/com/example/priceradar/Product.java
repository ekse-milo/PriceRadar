package com.example.priceradar;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Date;
import java.util.List;

public class Product {
    private String id;
    private String title;
    private String imageUrl;
    private String url;
    private float currentPrice;

    public Product() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public float getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(float currentPrice) { this.currentPrice = currentPrice; }

    public static class PriceEntry {
        private Date timestamp;
        private float price;

        public PriceEntry() {}

        public Date getTimestamp() { return timestamp; }
        public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }
        public float getPrice() { return price; }
        public void setPrice(float price) { this.price = price; }
    }
}