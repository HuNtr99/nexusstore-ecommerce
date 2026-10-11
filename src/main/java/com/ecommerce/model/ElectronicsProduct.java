package com.ecommerce.model;

/**
 * ElectronicsProduct - Concrete Product for Factory Pattern
 * Has warranty attribute specific to electronics
 */
public class ElectronicsProduct extends Product {
    private int warrantyYears;

    public ElectronicsProduct() {
        super();
        this.warrantyYears = 1;
    }

    public ElectronicsProduct(String productId, String name, String description,
                              double price, int stock, String vendorId) {
        super(productId, name, description, price, stock, "Electronics", vendorId);
        this.warrantyYears = 1;
    }

    @Override
    public String getDetails() {
        return "Electronics: " + getName() + " | Price: $" + getPrice()
                + " | Warranty: " + warrantyYears + " year(s)";
    }

    public void setWarrantyYears(int years) { this.warrantyYears = years; }
    public int getWarrantyYears() { return warrantyYears; }
}
