package com.ecommerce.repository.dao;

import com.ecommerce.database.DatabaseConnection;
import com.ecommerce.model.*;
import com.ecommerce.repository.interfaces.OrderRepository;
import java.sql.*;
import java.util.*;

/**
 * OrderDAO - JDBC Implementation of OrderRepository
 *
 * Handles order persistence and order items.
 * Manages order status transitions.
 *
 * Single Responsibility: Only handles order CRUD operations.
 */
public class OrderDAO implements OrderRepository {

    private ProductDAO productDAO = new ProductDAO();

    @Override
    public Order findById(String orderId) {
        String sql = "SELECT o.*, c.customerId, u.* FROM orders o " +
                     "JOIN customers c ON o.customerId = c.customerId " +
                     "JOIN users u ON c.userId = u.userId " +
                     "WHERE o.orderId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return hydrateOrder(conn, rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding order by ID: " + e.getMessage());
        }
        return null;
    }

    @Override
    public Collection<Order> findAll() {
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT o.*, c.customerId, u.* FROM orders o " +
                     "JOIN customers c ON o.customerId = c.customerId " +
                     "JOIN users u ON c.userId = u.userId";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                orders.add(hydrateOrder(conn, rs));
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding all orders: " + e.getMessage());
        }
        return orders;
    }

    @Override
    public List<Order> findByCustomer(String customerId) {
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT o.*, c.customerId, u.* FROM orders o " +
                     "JOIN customers c ON o.customerId = c.customerId " +
                     "JOIN users u ON c.userId = u.userId " +
                     "WHERE o.customerId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, customerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    orders.add(hydrateOrder(conn, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding orders by customer: " + e.getMessage());
        }
        return orders;
    }

    @Override
    public List<Order> findByStatus(String status) {
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT o.*, c.customerId, u.* FROM orders o " +
                     "JOIN customers c ON o.customerId = c.customerId " +
                     "JOIN users u ON c.userId = u.userId " +
                     "WHERE o.status = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, status);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    orders.add(hydrateOrder(conn, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding orders by status: " + e.getMessage());
        }
        return orders;
    }

    @Override
    public boolean save(Order order) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // Insert order
            String orderSql = "INSERT INTO orders (orderId, customerId, totalAmount, status, orderDate, shippingAddress) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(orderSql)) {
                pstmt.setString(1, order.getOrderId());
                pstmt.setString(2, order.getCustomer().getCustomerId());
                pstmt.setDouble(3, order.getTotalAmount());
                pstmt.setString(4, order.getStatus().toString());
                pstmt.setTimestamp(5, new java.sql.Timestamp(order.getOrderDate().getTime()));
                pstmt.setString(6, order.getShippingAddress());
                pstmt.executeUpdate();
            }

            // Insert order items
            String itemSql = "INSERT INTO order_items (orderId, productId, quantity, priceAtPurchase) VALUES (?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(itemSql)) {
                for (OrderItem item : order.getItems()) {
                    pstmt.setString(1, order.getOrderId());
                    pstmt.setString(2, item.getProduct().getProductId());
                    pstmt.setInt(3, item.getQuantity());
                    pstmt.setDouble(4, item.getPriceAtPurchase());
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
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
            System.err.println("[DAO] Error saving order: " + e.getMessage());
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
    public boolean updateStatus(String orderId, String newStatus) {
        String sql = "UPDATE orders SET status = ? WHERE orderId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newStatus);
            pstmt.setString(2, orderId);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error updating order status: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean delete(String orderId) {
        String sql = "DELETE FROM orders WHERE orderId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, orderId);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error deleting order: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean exists(String orderId) {
        String sql = "SELECT COUNT(*) FROM orders WHERE orderId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, orderId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error checking order existence: " + e.getMessage());
        }
        return false;
    }

    /**
     * Hydrate an Order object from ResultSet.
     * Includes loading order items.
     */
    private Order hydrateOrder(Connection conn, ResultSet rs) throws SQLException {
        String orderId = rs.getString("orderId");
        String customerId = rs.getString("customerId");
        double totalAmount = rs.getDouble("totalAmount");
        String status = rs.getString("status");
        java.sql.Timestamp orderDate = rs.getTimestamp("orderDate");
        String shippingAddress = rs.getString("shippingAddress");

        // Reconstruct customer object from result set
        String userId = rs.getString("userId");
        String username = rs.getString("username");
        String email = rs.getString("email");
        String password = rs.getString("password");
        String address = rs.getString("address");

        Customer customer = new Customer(userId, username, email, password);
        customer.setAddress(address);

        // Create order with empty items (will be populated next)
        List<CartItem> emptyItems = new ArrayList<>();
        Order order = new Order(orderId, customer, emptyItems, totalAmount, shippingAddress);
        order.updateStatus(OrderStatus.valueOf(status));

        // Load order items
        loadOrderItems(conn, order);

        return order;
    }

    /**
     * Load order items for an order from the database.
     */
    private void loadOrderItems(Connection conn, Order order) throws SQLException {
        String sql = "SELECT * FROM order_items WHERE orderId = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, order.getOrderId());
            try (ResultSet rs = pstmt.executeQuery()) {
                List<OrderItem> items = new ArrayList<>();
                while (rs.next()) {
                    String productId = rs.getString("productId");
                    int quantity = rs.getInt("quantity");
                    double priceAtPurchase = rs.getDouble("priceAtPurchase");

                    // Fetch product from database
                    Product product = productDAO.findById(productId);
                    if (product != null) {
                        OrderItem item = new OrderItem(product, quantity, priceAtPurchase);
                        items.add(item);
                    }
                }
                // Set items on order (via reflection since Order doesn't have setter)
                try {
                    java.lang.reflect.Field field = Order.class.getDeclaredField("items");
                    field.setAccessible(true);
                    field.set(order, items);
                } catch (Exception e) {
                    System.err.println("[DAO] Warning: Could not set order items: " + e.getMessage());
                }
            }
        }
    }
}
