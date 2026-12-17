package com.ecommerce.repository.dao;

import com.ecommerce.database.DatabaseConnection;
import com.ecommerce.model.*;
import com.ecommerce.repository.interfaces.UserRepository;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * UserDAO - JDBC Implementation of UserRepository
 *
 * Handles polymorphic user types:
 * - Customer (extends User)
 * - Vendor (extends User)
 * - Admin (extends User)
 *
 * Single Responsibility: Only handles user CRUD operations.
 * Does NOT handle business logic.
 */
public class UserDAO implements UserRepository {

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return hydrateUser(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding user by username: " + e.getMessage());
        }
        return null;
    }

    @Override
    public User findById(String userId) {
        String sql = "SELECT * FROM users WHERE userId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return hydrateUser(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding user by ID: " + e.getMessage());
        }
        return null;
    }

    @Override
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY username";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                users.add(hydrateUser(rs));
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding all users: " + e.getMessage());
        }
        return users;
    }

    @Override
    public boolean updateRole(String userId, String newRole) {
        // Each role has its own table. The old row is kept, because orders
        // and products may still refer to it.
        String roleSql;
        switch (newRole) {
            case "customer":
                roleSql = "INSERT OR IGNORE INTO customers (customerId, userId) VALUES ('CUST-' || ?1, ?1)";
                break;
            case "vendor":
                roleSql = "INSERT OR IGNORE INTO vendors (vendorId, userId, storeName) "
                        + "SELECT 'VEND-' || userId, userId, username FROM users WHERE userId = ?1";
                break;
            case "admin":
                roleSql = "INSERT OR IGNORE INTO admins (adminId, userId, role) "
                        + "VALUES ('ADMIN-' || ?1, ?1, 'Administrator')";
                break;
            default:
                return false;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement role = conn.prepareStatement(roleSql);
                 PreparedStatement user = conn.prepareStatement("UPDATE users SET userType = ? WHERE userId = ?")) {
                role.setString(1, userId);
                role.executeUpdate();
                user.setString(1, newRole);
                user.setString(2, userId);
                boolean changed = user.executeUpdate() > 0;
                conn.commit();
                return changed;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error changing role: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean save(User user) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // Insert into users table
            String userSql = "INSERT INTO users (userId, username, email, password, address, userType) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(userSql)) {
                pstmt.setString(1, user.getUserId());
                pstmt.setString(2, user.getUsername());
                pstmt.setString(3, user.getEmail());
                pstmt.setString(4, user.getPassword());
                pstmt.setString(5, user.getAddress());
                pstmt.setString(6, user.getUserType());
                pstmt.executeUpdate();
            }

            // Insert into type-specific table
            if (user instanceof Customer) {
                Customer cust = (Customer) user;
                String custSql = "INSERT INTO customers (customerId, userId) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(custSql)) {
                    pstmt.setString(1, cust.getCustomerId());
                    pstmt.setString(2, user.getUserId());
                    pstmt.executeUpdate();
                }
            } else if (user instanceof Vendor) {
                Vendor vend = (Vendor) user;
                String vendSql = "INSERT INTO vendors (vendorId, userId, storeName) VALUES (?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(vendSql)) {
                    pstmt.setString(1, vend.getVendorId());
                    pstmt.setString(2, user.getUserId());
                    pstmt.setString(3, vend.getStoreName());
                    pstmt.executeUpdate();
                }
            } else if (user instanceof Admin) {
                Admin admin = (Admin) user;
                String adminSql = "INSERT INTO admins (adminId, userId, role) VALUES (?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(adminSql)) {
                    pstmt.setString(1, admin.getAdminId());
                    pstmt.setString(2, user.getUserId());
                    pstmt.setString(3, admin.getRole());
                    pstmt.executeUpdate();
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
            System.err.println("[DAO] Error saving user: " + e.getMessage());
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
    public boolean update(User user) {
        String sql = "UPDATE users SET email = ?, password = ?, address = ? WHERE userId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, user.getEmail());
            pstmt.setString(2, user.getPassword());
            pstmt.setString(3, user.getAddress());
            pstmt.setString(4, user.getUserId());

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error updating user: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean delete(String userId) {
        String sql = "DELETE FROM users WHERE userId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, userId);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error deleting user: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean existsByUsername(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error checking user existence: " + e.getMessage());
        }
        return false;
    }

    /**
     * Hydrate a User object from ResultSet.
     * Handles polymorphic types (Customer, Vendor, Admin).
     */
    private User hydrateUser(ResultSet rs) throws SQLException {
        String userId = rs.getString("userId");
        String username = rs.getString("username");
        String email = rs.getString("email");
        String password = rs.getString("password");
        String address = rs.getString("address");
        String userType = rs.getString("userType");

        User user = null;

        if ("customer".equals(userType)) {
            user = new Customer(userId, username, email, password);
            user.setAddress(address);
        } else if ("vendor".equals(userType)) {
            String vendorId = getVendorId(userId);
            String storeName = getVendorStoreName(userId);
            Vendor vendor = new Vendor(userId, username, email, password, storeName != null ? storeName : "");
            user = vendor;
            user.setAddress(address);
        } else if ("admin".equals(userType)) {
            user = new Admin(userId, username, email, password);
            user.setAddress(address);
        }

        return user;
    }

    private String getVendorId(String userId) throws SQLException {
        String sql = "SELECT vendorId FROM vendors WHERE userId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("vendorId");
                }
            }
        }
        return null;
    }

    private String getVendorStoreName(String userId) throws SQLException {
        String sql = "SELECT storeName FROM vendors WHERE userId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("storeName");
                }
            }
        }
        return null;
    }
}
