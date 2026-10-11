package com.ecommerce.model;

/**
 * DigitalProduct - Concrete Product for Factory Pattern
 * Has downloadUrl attribute specific to digital goods
 */
public class DigitalProduct extends Product {
    private String downloadUrl;

    public DigitalProduct() {
        super();
        this.downloadUrl = "";
    }

    public DigitalProduct(String productId, String name, String description,
                          double price, int stock, String vendorId) {
        super(productId, name, description, price, stock, "Digital", vendorId);
        this.downloadUrl = "https://downloads.nexusstore.com/" + name.replace(" ", "_").toLowerCase();
    }

    @Override
    public String getDetails() {
        return "Digital: " + getName() + " | Price: $" + getPrice() + " | Download: " + downloadUrl;
    }

    public void setDownloadUrl(String url) { this.downloadUrl = url; }
    public String getDownloadUrl() { return downloadUrl; }
}
