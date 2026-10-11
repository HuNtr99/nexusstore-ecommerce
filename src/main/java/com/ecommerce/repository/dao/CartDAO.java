package com.ecommerce.repository.dao;

import com.ecommerce.database.DatabaseConnection;
import com.ecommerce.model.*;
import com.ecommerce.repository.interfaces.CartRepository;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * CartDAO - JDBC Implementation of CartRepository
 *
 * Handles shopping cart persistence.
 * Manages cart items.
 *
 * Single Responsibility: Only handles cart CRUD operations.
 */
public class CartDAO implements CartRepository {

    private ProductDAO productDAO = new ProductDAO();

    @Override
    public Cart findById(String cartId) {
        String sql = "SELECT * FROM carts WHERE cartId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, cartId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return hydrateCart(conn, rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding cart by ID: " + e.getMessage());
        }
        return null;
    }

    @Override
    public Cart findByUserId(String userId) {
        String sql = "SELECT * FROM carts WHERE userId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return hydrateCart(conn, rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding cart by user ID: " + e.getMessage());
        }
        return null;
    }

    @Override
    public boolean save(Cart cart) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // Insert cart
            String cartSql = "INSERT INTO carts (cartId, userId, totalAmount) VALUES (?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(cartSql)) {
                pstmt.setString(1, cart.getCartId());
                pstmt.setString(2, cart.getUserId());
                pstmt.setDouble(3, cart.getTotalAmount());
                pstmt.executeUpdate();
            }

            // Insert cart items
            if (cart.getItems() != null && !cart.getItems().isEmpty()) {
                String itemSql = "INSERT INTO cart_items (cartId, productId, quantity) VALUES (?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(itemSql)) {
                    for (CartItem item : cart.getItems()) {
                        pstmt.setString(1, cart.getCartId());
                        pstmt.setString(2, item.getProduct().getProductId());
                        pstmt.setInt(3, item.getQuantity());
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException re) {
                    System.err.println("[DAO] Rollback failed: " + re.getMessage());
                }
            }
            System.err.println("[DAO] Error saving cart: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("[DAO] Error closing connection: " + e.getMessage());
                }
            }
        }
        return false;
    }

    @Override
    public boolean updateTotal(String cartId, double totalAmount) {
        String sql = "UPDATE carts SET totalAmount = ? WHERE cartId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setDouble(1, totalAmount);
            pstmt.setString(2, cartId);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error updating cart total: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean clear(String cartId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // Delete all cart items
            String deleteItemsSql = "DELETE FROM cart_items WHERE cartId = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(deleteItemsSql)) {
                pstmt.setString(1, cartId);
                pstmt.executeUpdate();
            }

            // Update cart total to 0
            String updateCartSql = "UPDATE carts SET totalAmount = 0 WHERE cartId = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updateCartSql)) {
                pstmt.setString(1, cartId);
                pstmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException re) {
                    System.err.println("[DAO] Rollback failed: " + re.getMessage());
                }
            }
            System.err.println("[DAO] Error clearing cart: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("[DAO] Error closing connection: " + e.getMessage());
                }
            }
        }
        return false;
    }

    @Override
    public boolean delete(String cartId) {
        String sql = "DELETE FROM carts WHERE cartId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, cartId);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error deleting cart: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean exists(String cartId) {
        String sql = "SELECT COUNT(*) FROM carts WHERE cartId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, cartId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error checking cart existence: " + e.getMessage());
        }
        return false;
    }

    /**
     * Hydrate a Cart object from ResultSet.
     * Includes loading cart items.
     */
    private Cart hydrateCart(Connection conn, ResultSet rs) throws SQLException {
        String cartId = rs.getString("cartId");
        String userId = rs.getString("userId");
        double totalAmount = rs.getDouble("totalAmount");

        Cart cart = new Cart(cartId, userId);

        // Load cart items
        loadCartItems(conn, cart);

        // Recalculate total
        cart.calculateTotal();

        return cart;
    }

    /**
     * Load cart items from the database.
     */
    private void loadCartItems(Connection conn, Cart cart) throws SQLException {
        String sql = "SELECT * FROM cart_items WHERE cartId = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cart.getCartId());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String productId = rs.getString("productId");
                    int quantity = rs.getInt("quantity");

                    // Fetch product from database
                    Product product = productDAO.findById(productId);
                    if (product != null) {
                        cart.addItem(product, quantity);
                    }
                }
            }
        }
    }
}
