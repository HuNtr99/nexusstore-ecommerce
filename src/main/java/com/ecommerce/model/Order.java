package com.ecommerce.model;

import com.ecommerce.pattern.observer.OrderObserver;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Order class - acts as Subject in Observer Pattern
 * Single Responsibility: manages order data and notifies observers on status change
 * Does NOT handle email/SMS directly (that's the observer's job - SRP)
 */
public class Order {
    private String orderId;
    private Customer customer;
    private List<OrderItem> items;
    private double totalAmount;
    private OrderStatus status;
    private Date orderDate;
    private String shippingAddress;

    // Observer Pattern: list of registered observers
    private List<OrderObserver> observers;

    public Order(String orderId, Customer customer, List<CartItem> cartItems,
                 double totalAmount, String shippingAddress) {
        this.orderId = orderId;
        this.customer = customer;
        this.totalAmount = totalAmount;
        this.status = OrderStatus.PENDING;
        this.orderDate = new Date();
        this.shippingAddress = shippingAddress;
        this.observers = new ArrayList<>();

        // Convert CartItems to OrderItems
        this.items = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            this.items.add(new OrderItem(cartItem.getProduct(),
                    cartItem.getQuantity(), cartItem.getProduct().getPrice()));
        }
    }

    // Observer Pattern: attach observer
    public void attach(OrderObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    // Observer Pattern: detach observer
    public void detach(OrderObserver observer) {
        observers.remove(observer);
    }

    // Observer Pattern: notify all observers
    public void notifyObservers() {
        for (OrderObserver observer : observers) {
            observer.update(this);
        }
    }

    // Status change triggers notification to all observers
    public void updateStatus(OrderStatus status) {
        this.status = status;
        System.out.println("Order " + orderId + " status updated to: " + status);
        notifyObservers();
    }

    // Rebuild a saved order. Does not notify observers, since nothing changed.
    public void restore(OrderStatus status, Date orderDate, List<OrderItem> items) {
        this.status = status;
        this.orderDate = orderDate;
        this.items = items;
    }

    public double calculateTotal() {
        this.totalAmount = items.stream()
                .mapToDouble(OrderItem::calculateSubtotal)
                .sum();
        return totalAmount;
    }

    public String getOrderDetails() {
        return "Order ID: " + orderId + " | Total: $" + totalAmount + " | Status: " + status;
    }

    // Getters
    public String getOrderId() { return orderId; }
    public Customer getCustomer() { return customer; }
    public List<OrderItem> getItems() { return items; }
    public double getTotalAmount() { return totalAmount; }
    public OrderStatus getStatus() { return status; }
    public Date getOrderDate() { return orderDate; }
    public String getShippingAddress() { return shippingAddress; }
    public String getCustomerEmail() { return customer.getEmail(); }
    public String getCustomerPhone() { return "N/A"; }
}
