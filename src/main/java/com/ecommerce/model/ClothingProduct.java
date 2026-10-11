package com.ecommerce.model;

/**
 * ClothingProduct - Concrete Product for Factory Pattern
 * Has size attribute specific to clothing
 */
public class ClothingProduct extends Product {
    private String size;

    public ClothingProduct() {
        super();
        this.size = "M";
    }

    public ClothingProduct(String productId, String name, String description,
                           double price, int stock, String vendorId) {
        super(productId, name, description, price, stock, "Clothing", vendorId);
        this.size = "M";
    }

    @Override
    public String getDetails() {
        return "Clothing: " + getName() + " | Price: $" + getPrice() + " | Size: " + size;
    }

    public void setSize(String size) { this.size = size; }
    public String getSize() { return size; }
}


