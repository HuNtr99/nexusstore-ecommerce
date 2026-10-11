package com.ecommerce.repository.interfaces;

import com.ecommerce.model.Cart;

/**
 * CartRepository - Data access abstraction for Cart entities
 *
 * Manages shopping cart persistence.
 * Note: Carts are typically transient, but this repository
 * allows persistence if needed (e.g., saved carts, wishlist).
 */
public interface CartRepository {

    /**
     * Find cart by ID.
     * @param cartId the cart ID to search for
     * @return Cart object if found, null otherwise
     */
    Cart findById(String cartId);

    /**
     * Find cart by user ID.
     * @param userId the user ID
     * @return Cart object if found, null otherwise
     */
    Cart findByUserId(String userId);

    /**
     * Save a new cart.
     * @param cart the cart to save
     * @return true if successful, false otherwise
     */
    boolean save(Cart cart);

    /**
     * Update cart total amount.
     * @param cartId the cart ID
     * @param totalAmount the new total amount
     * @return true if successful, false otherwise
     */
    boolean updateTotal(String cartId, double totalAmount);

    /**
     * Clear cart items.
     * @param cartId the cart ID
     * @return true if successful, false otherwise
     */
    boolean clear(String cartId);

    /**
     * Delete a cart.
     * @param cartId the cart ID to delete
     * @return true if successful, false otherwise
     */
    boolean delete(String cartId);

    /**
     * Check if cart exists.
     * @param cartId the cart ID to check
     * @return true if cart exists, false otherwise
     */
    boolean exists(String cartId);
}
