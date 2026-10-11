package com.ecommerce.model;

/**
 * Product base class
 * Used by Factory Pattern to create specific product types
 */
public class Product {
    private String productId;
    private String name;
    private String description;
    private double price;
    private int stock;
    private String category;
    private String vendorId;
    private String imageUrl;

    public Product() {}

    public Product(String productId, String name, String description,
                   double price, int stock, String category, String vendorId) {
        this.productId = productId;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.category = category;
        this.vendorId = vendorId;
        this.imageUrl = "";
    }

    public String getDetails() {
        return "Product: " + name + " | Price: $" + price + " | Stock: " + stock;
    }

    public void updateStock(int quantity) {
        this.stock = quantity;
    }

    public void decrementStock(int quantity) {
        if (this.stock >= quantity) {
            this.stock -= quantity;
        }
    }

    // Getters
    public String getProductId() { return productId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }
    public String getCategory() { return category; }
    public String getVendorId() { return vendorId; }
    public String getImageUrl() { return imageUrl; }

    // Setters
    public void setProductId(String productId) { this.productId = productId; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setPrice(double price) { this.price = price; }
    public void setStock(int stock) { this.stock = stock; }
    public void setCategory(String category) { this.category = category; }
    public void setVendorId(String vendorId) { this.vendorId = vendorId; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
