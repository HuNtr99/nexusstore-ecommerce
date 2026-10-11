package com.ecommerce.database;

import java.io.*;
import java.nio.file.*;
import java.sql.*;

/**
 * DatabaseInitializer - Schema Creation and Data Loading
 *
 * Responsibilities:
 * 1. Create database schema if it doesn't exist
 * 2. Load sample data on first run
 * 3. Handle initialization errors gracefully
 *
 * Call DatabaseInitializer.initialize() on application startup.
 */
public class DatabaseInitializer {

    /**
     * Initialize the database schema and load sample data if needed.
     */
    public static void initialize() {
        try {
            createSchema();
            loadSampleData();
            System.out.println("[DATABASE] Initialization complete.");
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] Initialization failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    /**
     * Create database schema from schema.sql file.
     */
    private static void createSchema() throws SQLException {
        String schema = readSchemaFile();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Execute schema creation
            String[] statements = schema.split(";");
            for (String sql : statements) {
                if (sql.trim().isEmpty() || sql.trim().startsWith("--")) {
                    continue;
                }
                try {
                    stmt.execute(sql.trim());
                } catch (SQLException e) {
                    // Table already exists - continue
                    if (!e.getMessage().contains("already exists")) {
                        throw e;
                    }
                }
            }
            System.out.println("[DATABASE] Schema created/verified.");
        }
    }

    /**
     * Load sample data into the database.
     * Check if data already exists to avoid duplicates.
     */
    private static void loadSampleData() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Check if sample data already exists
            if (userExists(conn, "john_doe")) {
                System.out.println("[DATABASE] Sample data already loaded.");
                return;
            }

            System.out.println("[DATABASE] Loading sample data...");
            loadUsersData(conn);
            loadProductsData(conn);
            System.out.println("[DATABASE] Sample data loaded successfully.");
        }
    }

    /**
     * Check if a user already exists.
     */
    private static boolean userExists(Connection conn, String username) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Load users and their subtypes (Customer, Vendor, Admin).
     */
    private static void loadUsersData(Connection conn) throws SQLException {
        conn.setAutoCommit(false);
        try {
            // User 1: Customer john_doe
            String userId1 = "U001";
            insertUser(conn, userId1, "john_doe", "john@email.com", "password123", "123 Main Street, Kuala Lumpur", "customer");
            insertCustomer(conn, "CUST-U001", userId1);

            // User 2: Vendor tech_store
            String userId2 = "U002";
            insertUser(conn, userId2, "tech_store", "tech@store.com", "vendor123", "", "vendor");
            insertVendor(conn, "VEND-U002", userId2, "TechStore Pro");

            // User 3: Admin
            String userId3 = "U003";
            insertUser(conn, userId3, "admin", "admin@store.com", "admin123", "", "admin");
            insertAdmin(conn, "ADMIN-U003", userId3, "System Administrator");

            // User 4: Vendor fashion_hub
            String userId4 = "U004";
            insertUser(conn, userId4, "fashion_hub", "fashion@hub.com", "vendor123", "", "vendor");
            insertVendor(conn, "VEND-U004", userId4, "Fashion Hub");

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /**
     * Load products with their specific types (Electronics, Clothing, Digital).
     */
    private static void loadProductsData(Connection conn) throws SQLException {
        conn.setAutoCommit(false);
        try {
            // Electronics Products - Vendor: tech_store (VEND-U002)
            insertElectronicsProduct(conn, "PROD001", "MacBook Pro 14\"",
                    "Apple M3 Pro chip, 18GB RAM, 512GB SSD. The ultimate laptop for professionals.",
                    1999.99, 50, "VEND-U002",
                    "https://store.storeimages.cdn-apple.com/4982/as-images.apple.com/is/mbp14-spacegray-select-202310", 1);

            insertElectronicsProduct(conn, "PROD002", "iPhone 15 Pro",
                    "Titanium design, A17 Pro chip, 48MP camera system. The most advanced iPhone ever.",
                    1099.99, 80, "VEND-U002",
                    "https://store.storeimages.cdn-apple.com/4982/as-images.apple.com/is/iphone15pro-naturalblack-select", 1);

            insertElectronicsProduct(conn, "PROD003", "AirPods Pro (2nd Gen)",
                    "Active Noise Cancellation, Adaptive Audio, MagSafe Charging Case.",
                    249.99, 120, "VEND-U002",
                    "https://store.storeimages.cdn-apple.com/4982/as-images.apple.com/is/MQD83", 1);

            insertElectronicsProduct(conn, "PROD004", "Apple Watch Series 9",
                    "Advanced health sensors, Always-On Retina display, Carbon neutral.",
                    399.99, 60, "VEND-U002", "", 1);

            insertElectronicsProduct(conn, "PROD005", "iPad Pro 12.9\"",
                    "M2 chip, Liquid Retina XDR display, Thunderbolt connectivity.",
                    1099.99, 40, "VEND-U002", "", 1);

            // Clothing Products - Vendor: fashion_hub (VEND-U004)
            insertClothingProduct(conn, "PROD006", "Classic White Oxford Shirt",
                    "Premium 100% cotton, tailored fit, wrinkle-resistant.",
                    89.99, 200, "VEND-U004", "", "M");

            insertClothingProduct(conn, "PROD007", "Minimalist Tech Jacket",
                    "Water-resistant, lightweight, zip pockets, perfect for travel.",
                    199.99, 75, "VEND-U004", "", "L");

            // Digital Product - Vendor: tech_store (VEND-U002)
            insertDigitalProduct(conn, "PROD008", "Java Design Patterns Masterclass",
                    "Complete guide to SOLID principles and GoF design patterns. 12 hours of video.",
                    49.99, 9999, "VEND-U002",
                    "https://downloads.nexusstore.com/java_design_patterns_masterclass");

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static void insertUser(Connection conn, String userId, String username, String email,
                                   String password, String address, String userType) throws SQLException {
        String sql = "INSERT INTO users (userId, username, email, password, address, userType) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            pstmt.setString(2, username);
            pstmt.setString(3, email);
            pstmt.setString(4, password);
            pstmt.setString(5, address);
            pstmt.setString(6, userType);
            pstmt.executeUpdate();
        }
    }

    private static void insertCustomer(Connection conn, String customerId, String userId) throws SQLException {
        String sql = "INSERT INTO customers (customerId, userId) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, customerId);
            pstmt.setString(2, userId);
            pstmt.executeUpdate();
        }
    }

    private static void insertVendor(Connection conn, String vendorId, String userId, String storeName) throws SQLException {
        String sql = "INSERT INTO vendors (vendorId, userId, storeName) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, vendorId);
            pstmt.setString(2, userId);
            pstmt.setString(3, storeName);
            pstmt.executeUpdate();
        }
    }

    private static void insertAdmin(Connection conn, String adminId, String userId, String role) throws SQLException {
        String sql = "INSERT INTO admins (adminId, userId, role) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, adminId);
            pstmt.setString(2, userId);
            pstmt.setString(3, role);
            pstmt.executeUpdate();
        }
    }

    private static void insertElectronicsProduct(Connection conn, String productId, String name, String description,
                                                  double price, int stock, String vendorId, String imageUrl, int warranty) throws SQLException {
        String sql = "INSERT INTO products (productId, name, description, price, stock, category, vendorId, imageUrl) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setString(2, name);
            pstmt.setString(3, description);
            pstmt.setDouble(4, price);
            pstmt.setInt(5, stock);
            pstmt.setString(6, "Electronics");
            pstmt.setString(7, vendorId);
            pstmt.setString(8, imageUrl);
            pstmt.executeUpdate();
        }

        // Insert electronics-specific data
        sql = "INSERT INTO electronics_products (productId, warrantyYears) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setInt(2, warranty);
            pstmt.executeUpdate();
        }
    }

    private static void insertClothingProduct(Connection conn, String productId, String name, String description,
                                              double price, int stock, String vendorId, String imageUrl, String size) throws SQLException {
        String sql = "INSERT INTO products (productId, name, description, price, stock, category, vendorId, imageUrl) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setString(2, name);
            pstmt.setString(3, description);
            pstmt.setDouble(4, price);
            pstmt.setInt(5, stock);
            pstmt.setString(6, "Clothing");
            pstmt.setString(7, vendorId);
            pstmt.setString(8, imageUrl);
            pstmt.executeUpdate();
        }

        // Insert clothing-specific data
        sql = "INSERT INTO clothing_products (productId, size) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setString(2, size);
            pstmt.executeUpdate();
        }
    }

    private static void insertDigitalProduct(Connection conn, String productId, String name, String description,
                                             double price, int stock, String vendorId, String downloadUrl) throws SQLException {
        String sql = "INSERT INTO products (productId, name, description, price, stock, category, vendorId) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setString(2, name);
            pstmt.setString(3, description);
            pstmt.setDouble(4, price);
            pstmt.setInt(5, stock);
            pstmt.setString(6, "Digital");
            pstmt.setString(7, vendorId);
            pstmt.executeUpdate();
        }

        // Insert digital-specific data
        sql = "INSERT INTO digital_products (productId, downloadUrl) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setString(2, downloadUrl);
            pstmt.executeUpdate();
        }
    }

    /**
     * Read the schema.sql file from classpath.
     */
    private static String readSchemaFile() {
        try {
            String classPath = DatabaseInitializer.class.getClassLoader().getResource("").getPath();
            Path schemaPath = Paths.get(classPath, "..", "..", "..", "main", "java", "com", "ecommerce", "database", "schema.sql");

            if (Files.exists(schemaPath)) {
                return new String(Files.readAllBytes(schemaPath));
            }

            // Fallback: try to read from Java resources
            InputStream is = DatabaseInitializer.class.getResourceAsStream("/com/ecommerce/database/schema.sql");
            if (is != null) {
                return new String(is.readAllBytes());
            }

            // Last resort: embedded minimal schema
            return getEmbeddedSchema();
        } catch (Exception e) {
            System.err.println("[DATABASE] Warning: Could not read schema.sql, using embedded schema");
            return getEmbeddedSchema();
        }
    }

    /**
     * Fallback embedded schema (minimal, but functional).
     */
    private static String getEmbeddedSchema() {
        return """
                CREATE TABLE IF NOT EXISTS users (
                    userId TEXT PRIMARY KEY,
                    username TEXT NOT NULL UNIQUE,
                    email TEXT NOT NULL,
                    password TEXT NOT NULL,
                    address TEXT,
                    userType TEXT NOT NULL
                );
                
                CREATE TABLE IF NOT EXISTS customers (
                    customerId TEXT PRIMARY KEY,
                    userId TEXT NOT NULL UNIQUE,
                    FOREIGN KEY (userId) REFERENCES users(userId)
                );
                
                CREATE TABLE IF NOT EXISTS vendors (
                    vendorId TEXT PRIMARY KEY,
                    userId TEXT NOT NULL UNIQUE,
                    storeName TEXT NOT NULL,
                    FOREIGN KEY (userId) REFERENCES users(userId)
                );
                
                CREATE TABLE IF NOT EXISTS admins (
                    adminId TEXT PRIMARY KEY,
                    userId TEXT NOT NULL UNIQUE,
                    role TEXT NOT NULL,
                    FOREIGN KEY (userId) REFERENCES users(userId)
                );
                
                CREATE TABLE IF NOT EXISTS products (
                    productId TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    description TEXT,
                    price REAL NOT NULL,
                    stock INTEGER NOT NULL,
                    category TEXT NOT NULL,
                    vendorId TEXT NOT NULL,
                    imageUrl TEXT,
                    FOREIGN KEY (vendorId) REFERENCES vendors(vendorId)
                );
                
                CREATE TABLE IF NOT EXISTS electronics_products (
                    productId TEXT PRIMARY KEY,
                    warrantyYears INTEGER,
                    FOREIGN KEY (productId) REFERENCES products(productId)
                );
                
                CREATE TABLE IF NOT EXISTS clothing_products (
                    productId TEXT PRIMARY KEY,
                    size TEXT,
                    FOREIGN KEY (productId) REFERENCES products(productId)
                );
                
                CREATE TABLE IF NOT EXISTS digital_products (
                    productId TEXT PRIMARY KEY,
                    downloadUrl TEXT,
                    FOREIGN KEY (productId) REFERENCES products(productId)
                );
                
                CREATE TABLE IF NOT EXISTS carts (
                    cartId TEXT PRIMARY KEY,
                    userId TEXT NOT NULL,
                    totalAmount REAL NOT NULL,
                    FOREIGN KEY (userId) REFERENCES users(userId)
                );
                
                CREATE TABLE IF NOT EXISTS cart_items (
                    cartId TEXT NOT NULL,
                    productId TEXT NOT NULL,
                    quantity INTEGER NOT NULL,
                    PRIMARY KEY (cartId, productId),
                    FOREIGN KEY (cartId) REFERENCES carts(cartId),
                    FOREIGN KEY (productId) REFERENCES products(productId)
                );
                
                CREATE TABLE IF NOT EXISTS orders (
                    orderId TEXT PRIMARY KEY,
                    customerId TEXT NOT NULL,
                    totalAmount REAL NOT NULL,
                    status TEXT NOT NULL,
                    orderDate TIMESTAMP NOT NULL,
                    shippingAddress TEXT NOT NULL,
                    FOREIGN KEY (customerId) REFERENCES customers(customerId)
                );
                
                CREATE TABLE IF NOT EXISTS order_items (
                    orderId TEXT NOT NULL,
                    productId TEXT NOT NULL,
                    quantity INTEGER NOT NULL,
                    priceAtPurchase REAL NOT NULL,
                    PRIMARY KEY (orderId, productId),
                    FOREIGN KEY (orderId) REFERENCES orders(orderId),
                    FOREIGN KEY (productId) REFERENCES products(productId)
                );
                """;
    }
}
