package com.ecommerce.model;

import java.util.List;

/**
 * OrderItem - snapshot of a product at time of purchase
 * Records priceAtPurchase to preserve historical accuracy
 */
public class OrderItem {
    private Product product;
    private int quantity;
    private double priceAtPurchase;

    public OrderItem(Product product, int quantity, double priceAtPurchase) {
        this.product = product;
        this.quantity = quantity;
        this.priceAtPurchase = priceAtPurchase;
    }

    public double calculateSubtotal() {
        return priceAtPurchase * quantity;
    }

    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public double getPriceAtPurchase() { return priceAtPurchase; }
}
