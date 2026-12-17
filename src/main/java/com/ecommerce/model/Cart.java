package com.ecommerce.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Cart class - manages shopping cart
 * Single Responsibility: only handles cart data management
 */
public class Cart {
    private String cartId;
    private String userId;
    private List<CartItem> items;
    private double totalAmount;

    public Cart(String cartId, String userId) {
        this.cartId = cartId;
        this.userId = userId;
        this.items = new ArrayList<>();
        this.totalAmount = 0.0;
    }

    /** Returns false if there is not enough stock. */
    public boolean addItem(Product product, int quantity) {
        // Check if item already in cart
        for (CartItem item : items) {
            if (item.getProduct().getProductId().equals(product.getProductId())) {
                if (product.getStock() < item.getQuantity() + quantity) {
                    return false;
                }
                item.setQuantity(item.getQuantity() + quantity);
                calculateTotal();
                return true;
            }
        }
        // Check stock availability
        if (product.getStock() < quantity) {
            System.out.println("Limited Stock: Only " + product.getStock() + " available.");
            return false;
        }
        items.add(new CartItem(product, quantity));
        calculateTotal();
        return true;
    }

    public void removeItem(String productId) {
        items.removeIf(item -> item.getProduct().getProductId().equals(productId));
        calculateTotal();
    }

    public void updateQuantity(String productId, int quantity) {
        for (CartItem item : items) {
            if (item.getProduct().getProductId().equals(productId)) {
                item.setQuantity(quantity);
                calculateTotal();
                return;
            }
        }
    }

    public double calculateTotal() {
        this.totalAmount = items.stream()
                .mapToDouble(CartItem::calculateSubtotal)
                .sum();
        return totalAmount;
    }

    public void clear() {
        items.clear();
        totalAmount = 0.0;
    }

    public String getCartId() { return cartId; }
    public String getUserId() { return userId; }
    public List<CartItem> getItems() { return items; }
    public double getTotalAmount() { return totalAmount; }
}
