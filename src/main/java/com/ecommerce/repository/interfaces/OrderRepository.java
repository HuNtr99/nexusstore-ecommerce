package com.ecommerce.repository.interfaces;

import com.ecommerce.model.Order;
import java.util.Collection;
import java.util.List;

/**
 * OrderRepository - Data access abstraction for Order entities
 *
 * Handles order persistence including status updates
 * and order item line items.
 */
public interface OrderRepository {

    /**
     * Find order by ID.
     * @param orderId the order ID to search for
     * @return Order object if found, null otherwise
     */
    Order findById(String orderId);

    /**
     * Get all orders.
     * @return collection of all orders
     */
    Collection<Order> findAll();

    /**
     * Find orders by customer.
     * @param customerId the customer ID
     * @return list of orders for the customer
     */
    List<Order> findByCustomer(String customerId);

    /**
     * Find orders by status.
     * @param status the order status (PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED)
     * @return list of orders with the given status
     */
    List<Order> findByStatus(String status);

    /**
     * Save a new order.
     * @param order the order to save
     * @return true if successful, false otherwise
     */
    boolean save(Order order);

    /**
     * Update order status.
     * @param orderId the order ID
     * @param newStatus the new status
     * @return true if successful, false otherwise
     */
    boolean updateStatus(String orderId, String newStatus);

    /**
     * Delete an order.
     * @param orderId the order ID to delete
     * @return true if successful, false otherwise
     */
    boolean delete(String orderId);

    /**
     * Check if order exists.
     * @param orderId the order ID to check
     * @return true if order exists, false otherwise
     */
    boolean exists(String orderId);
}
