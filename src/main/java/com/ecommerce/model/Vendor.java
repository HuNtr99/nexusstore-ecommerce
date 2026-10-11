package com.ecommerce.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Vendor class - extends User
 * Manages product listings and inventory
 */
public class Vendor extends User {
    private String vendorId;
    private String storeName;
    private List<Product> products;

    public Vendor(String userId, String username, String email, String password, String storeName) {
        super(userId, username, email, password, "vendor");
        this.vendorId = "VEND-" + userId;
        this.storeName = storeName;
        this.products = new ArrayList<>();
    }

    public void addProduct(Product product) {
        products.add(product);
        System.out.println(storeName + " added: " + product.getName());
    }

    public void updateProduct(Product product, String newName, double newPrice) {
        product.setName(newName);
        product.setPrice(newPrice);
    }

    public void manageInventory(Product product, int newStock) {
        if (newStock < 0) {
            System.out.println("Error: Stock cannot be negative.");
            return;
        }
        product.updateStock(newStock);
        System.out.println("Stock updated for: " + product.getName() + " -> " + newStock);
    }

    public void fulfillOrder(Order order) {
        order.updateStatus(OrderStatus.SHIPPED);
        System.out.println("Order " + order.getOrderId() + " marked as SHIPPED by " + storeName);
    }

    public String getVendorId() { return vendorId; }
    public String getStoreName() { return storeName; }
    public List<Product> getProducts() { return products; }
}
