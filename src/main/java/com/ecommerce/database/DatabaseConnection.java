package com.ecommerce.database;

import java.sql.*;

/**
 * DatabaseConnection - JDBC Connection Management Utility
 *
 * Single Responsibility Principle:
 * Centralized management of SQLite database connections.
 * Handles connection creation and resource management.
 *
 * Usage:
 *   Connection conn = DatabaseConnection.getConnection();
 *   try (conn) {
 *       // Use connection
 *   }
 */
public class DatabaseConnection {

    private static final String DB_URL = "jdbc:sqlite:nexusstore.db";

    static {
        try {
            // Load SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite JDBC Driver not found: " + e.getMessage());
            throw new RuntimeException("Failed to load SQLite JDBC driver", e);
        }
    }

    /**
     * Get a new connection to the SQLite database.
     * Caller is responsible for closing the connection.
     */
    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        // Enable foreign key constraints in SQLite
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    /**
     * Close a connection safely (null-safe).
     */
    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                System.err.println("Error closing connection: " + e.getMessage());
            }
        }
    }

    /**
     * Close a statement safely (null-safe).
     */
    public static void closeStatement(Statement stmt) {
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                System.err.println("Error closing statement: " + e.getMessage());
            }
        }
    }

    /**
     * Close a result set safely (null-safe).
     */
    public static void closeResultSet(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                System.err.println("Error closing result set: " + e.getMessage());
            }
        }
    }
}
