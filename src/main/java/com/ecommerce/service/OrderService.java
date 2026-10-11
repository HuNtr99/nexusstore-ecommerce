package com.ecommerce.service;

import com.ecommerce.model.*;
import com.ecommerce.pattern.observer.*;
import com.ecommerce.pattern.strategy.*;
import com.ecommerce.repository.interfaces.OrderRepository;
import com.ecommerce.repository.dao.OrderDAO;

/**
 * OrderService - Business Logic Layer
 *
 * Dependency Inversion Principle (DIP):
 * This high-level service class wires together the Strategy Pattern (payment)
 * and Observer Pattern (notifications) without knowing concrete implementations.
 *
 * Follows the Sequence Diagram: checkout() -> payment -> observer notifications
 */
public class OrderService {

    private OrderRepository orderRepository;

    /**
     * Constructor with dependency injection.
     */
    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /**
     * Default constructor - uses OrderDAO implementation.
     */
    public OrderService() {
        this(new OrderDAO());
    }

    /**
     * Full checkout flow as per Sequence Diagram (Figure 2.5):
     * 1. Customer triggers checkout from Cart
     * 2. Cart calculates total, creates Order
     * 3. Order saved to DB
     * 4. PaymentProcessor processes payment via Strategy Pattern
     * 5. If success -> updateStatus(CONFIRMED) -> notifyObservers()
     *    Observers: EmailNotification, SMSNotification, InventoryManager
     * 6. If fail -> updateStatus(CANCELLED)
     */
    public CheckoutResult checkout(Customer customer, String paymentMethod,
                                    String paymentDetail1, String paymentDetail2) {

        // Step 1: Get cart items
        Cart cart = customer.getCart();
        if (cart.getItems().isEmpty()) {
            return new CheckoutResult(false, null, "Cart is empty.");
        }

        // Step 2: Calculate total and create Order
        double total = cart.calculateTotal();
        String orderId = "ORD-" + System.currentTimeMillis();
        Order order = new Order(orderId, customer, cart.getItems(), total, customer.getAddress());

        // Step 3: Register Observers (Observer Pattern)
        order.attach(new EmailNotification());
        order.attach(new SMSNotification());
        order.attach(new InventoryManager());

        // Step 4: Save order to repository
        if (!orderRepository.save(order)) {
            return new CheckoutResult(false, null, "Failed to create order");
        }
        customer.getOrderHistory().add(order);

        // Step 5: Configure Strategy Pattern based on payment method choice
        PaymentProcessor processor = new PaymentProcessor();
        PaymentStrategy strategy = resolvePaymentStrategy(paymentMethod, paymentDetail1, paymentDetail2);
        processor.setPaymentStrategy(strategy);

        // Step 6: Process payment
        boolean paymentSuccess = processor.processPayment(total);

        // Step 7: Update order status based on payment result -> triggers Observer notifications
        if (paymentSuccess) {
            order.updateStatus(OrderStatus.CONFIRMED);
            orderRepository.updateStatus(orderId, OrderStatus.CONFIRMED.toString());
            cart.clear();
            return new CheckoutResult(true, order, "Payment successful! Order confirmed.");
        } else {
            order.updateStatus(OrderStatus.CANCELLED);
            orderRepository.updateStatus(orderId, OrderStatus.CANCELLED.toString());
            return new CheckoutResult(false, order, "Payment failed. Order cancelled.");
        }
    }

    /**
     * Resolves the correct PaymentStrategy based on user selection.
     * Open/Closed: Add new payment types here without modifying PaymentProcessor.
     */
    private PaymentStrategy resolvePaymentStrategy(String method, String detail1, String detail2) {
        switch (method.toLowerCase()) {
            case "creditcard":
            case "credit_card":
                String[] parts = detail1.split(",");
                String cardNum = parts.length > 0 ? parts[0].trim() : "0000000000000000";
                String expiry  = parts.length > 1 ? parts[1].trim() : "12/25";
                String cvv     = parts.length > 2 ? parts[2].trim() : "000";
                return new CreditCardPayment(cardNum, expiry, cvv);
            case "paypal":
                return new PayPalPayment(detail1);
            case "banktransfer":
            case "bank_transfer":
                return new BankTransferPayment(detail1, detail2 != null ? detail2 : "Bank");
            default:
                // Default to credit card for unknown methods
                return new CreditCardPayment("4000000000001234", "12/25", "123");
        }
    }

    public void updateOrderStatus(String orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId);
        if (order != null) {
            // Re-attach observers before updating status
            order.attach(new EmailNotification());
            order.attach(new SMSNotification());
            order.attach(new InventoryManager());
            order.updateStatus(newStatus);
            orderRepository.updateStatus(orderId, newStatus.toString());
        }
    }

    // Inner result class
    public static class CheckoutResult {
        public boolean success;
        public Order order;
        public String message;

        public CheckoutResult(boolean success, Order order, String message) {
            this.success = success;
            this.order = order;
            this.message = message;
        }
    }
}
