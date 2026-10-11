package com.ecommerce.pattern.strategy;

/**
 * PaymentProcessor - Context class for Strategy Pattern
 *
 * Dependency Inversion Principle (DIP):
 * This HIGH-LEVEL class depends on the PaymentStrategy ABSTRACTION,
 * not on concrete payment classes like CreditCardPayment.
 *
 * Strategy can be swapped at RUNTIME - customer can change payment method.
 */
public class PaymentProcessor {
    // Depends on abstraction (interface), not concrete class - DIP
    private PaymentStrategy paymentStrategy;

    public void setPaymentStrategy(PaymentStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Payment strategy cannot be null.");
        }
        this.paymentStrategy = strategy;
        System.out.println("Payment strategy set to: " + strategy.getPaymentMethod());
    }

    public boolean processPayment(double amount) {
        if (paymentStrategy == null) {
            throw new IllegalStateException("No payment strategy selected.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive.");
        }
        return paymentStrategy.pay(amount);
    }

    public String getCurrentPaymentMethod() {
        return paymentStrategy != null ? paymentStrategy.getPaymentMethod() : "None";
    }
}
