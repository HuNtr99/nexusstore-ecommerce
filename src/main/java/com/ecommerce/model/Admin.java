package com.ecommerce.model;

import java.util.List;

/**
 * Admin class - extends User
 * Manages users, products, reports
 */
public class Admin extends User {
    private String adminId;
    private String role;

    public Admin(String userId, String username, String email, String password) {
        super(userId, username, email, password, "admin");
        this.adminId = "ADMIN-" + userId;
        this.role = "System Administrator";
    }

    public void addProduct(Product product, List<Product> catalog) {
        catalog.add(product);
        System.out.println("Admin added product: " + product.getName());
    }

    public void updateProduct(Product product, String newName, double newPrice) {
        product.setName(newName);
        product.setPrice(newPrice);
        System.out.println("Admin updated product: " + newName);
    }

    public void deleteProduct(String productId, List<Product> catalog) {
        catalog.removeIf(p -> p.getProductId().equals(productId));
        System.out.println("Admin deleted product ID: " + productId);
    }

    public Report viewReports(List<Order> orders) {
        return new Report("ADMIN_REPORT", orders);
    }

    public String getAdminId() { return adminId; }
    public String getRole() { return role; }
}
