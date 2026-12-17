package com.ecommerce.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Customer class - extends User
 * LSP: Can substitute User wherever needed
 */
public class Customer extends User {
    private String customerId;
    private Cart cart;
    private List<Order> orderHistory;

    public Customer(String userId, String username, String email, String password) {
        super(userId, username, email, password, "customer");
        this.customerId = "CUST-" + userId;
        this.cart = new Cart("CART-" + userId, userId);
        this.orderHistory = new ArrayList<>();
    }

    public List<Product> browseProducts(List<Product> catalog, String keyword) {
        List<Product> results = new ArrayList<>();
        for (Product p : catalog) {
            if (p.getName().toLowerCase().contains(keyword.toLowerCase()) ||
                p.getCategory().toLowerCase().contains(keyword.toLowerCase())) {
                results.add(p);
            }
        }
        return results;
    }

    public boolean addToCart(Product product, int quantity) {
        return cart.addItem(product, quantity);
    }

    public Order checkout() {
        if (cart.getItems().isEmpty()) return null;
        String orderId = "ORD-" + System.currentTimeMillis();
        Order order = new Order(orderId, this, cart.getItems(), cart.calculateTotal(), getAddress());
        orderHistory.add(order);
        cart.clear();
        return order;
    }

    public String getCustomerId() { return customerId; }
    public Cart getCart() { return cart; }
    public List<Order> getOrderHistory() { return orderHistory; }
}
