package com.ecommerce.pattern.strategy;

/**
 * PaymentStrategy Interface - Strategy Pattern
 * Open/Closed Principle: Add new payment methods by creating new classes,
 * NOT by modifying existing code.
 *
 * Dependency Inversion Principle: High-level PaymentProcessor depends on this
 * abstraction, not on concrete implementations.
 */
public interface PaymentStrategy {
    boolean pay(double amount);
    String getPaymentMethod();
}
