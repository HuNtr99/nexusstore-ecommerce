package com.ecommerce.model;

/**
 * OrderStatus enum - represents the lifecycle of an order
 * Used in Observer Pattern to trigger notifications on status change
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED
}
