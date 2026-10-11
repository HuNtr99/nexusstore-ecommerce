-- NexusStore Database Schema
-- SQLite DDL for e-commerce system
-- Implements layered architecture with SOLID principles

-- ============================================
-- USERS TABLE (Base for polymorphic types)
-- ============================================
CREATE TABLE IF NOT EXISTS users (
    userId TEXT PRIMARY KEY,
    username TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL,
    password TEXT NOT NULL,
    address TEXT,
    userType TEXT NOT NULL CHECK(userType IN ('customer', 'vendor', 'admin')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- CUSTOMER TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS customers (
    customerId TEXT PRIMARY KEY,
    userId TEXT NOT NULL UNIQUE,
    FOREIGN KEY (userId) REFERENCES users(userId) ON DELETE CASCADE
);

-- ============================================
-- VENDOR TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS vendors (
    vendorId TEXT PRIMARY KEY,
    userId TEXT NOT NULL UNIQUE,
    storeName TEXT NOT NULL,
    FOREIGN KEY (userId) REFERENCES users(userId) ON DELETE CASCADE
);

-- ============================================
-- ADMIN TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS admins (
    adminId TEXT PRIMARY KEY,
    userId TEXT NOT NULL UNIQUE,
    role TEXT NOT NULL,
    FOREIGN KEY (userId) REFERENCES users(userId) ON DELETE CASCADE
);

-- ============================================
-- PRODUCTS TABLE (Base for polymorphic types)
-- ============================================
CREATE TABLE IF NOT EXISTS products (
    productId TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT,
    price REAL NOT NULL CHECK(price >= 0),
    stock INTEGER NOT NULL CHECK(stock >= 0),
    category TEXT NOT NULL CHECK(category IN ('Electronics', 'Clothing', 'Digital')),
    vendorId TEXT NOT NULL,
    imageUrl TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (vendorId) REFERENCES vendors(vendorId) ON DELETE CASCADE
);

-- ============================================
-- ELECTRONICS_PRODUCTS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS electronics_products (
    productId TEXT PRIMARY KEY,
    warrantyYears INTEGER DEFAULT 1 CHECK(warrantyYears >= 0),
    FOREIGN KEY (productId) REFERENCES products(productId) ON DELETE CASCADE
);

-- ============================================
-- CLOTHING_PRODUCTS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS clothing_products (
    productId TEXT PRIMARY KEY,
    size TEXT DEFAULT 'M',
    FOREIGN KEY (productId) REFERENCES products(productId) ON DELETE CASCADE
);

-- ============================================
-- DIGITAL_PRODUCTS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS digital_products (
    productId TEXT PRIMARY KEY,
    downloadUrl TEXT NOT NULL,
    FOREIGN KEY (productId) REFERENCES products(productId) ON DELETE CASCADE
);

-- ============================================
-- CARTS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS carts (
    cartId TEXT PRIMARY KEY,
    userId TEXT NOT NULL,
    totalAmount REAL NOT NULL DEFAULT 0.0 CHECK(totalAmount >= 0),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (userId) REFERENCES users(userId) ON DELETE CASCADE
);

-- ============================================
-- CART_ITEMS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS cart_items (
    cartId TEXT NOT NULL,
    productId TEXT NOT NULL,
    quantity INTEGER NOT NULL CHECK(quantity > 0),
    PRIMARY KEY (cartId, productId),
    FOREIGN KEY (cartId) REFERENCES carts(cartId) ON DELETE CASCADE,
    FOREIGN KEY (productId) REFERENCES products(productId) ON DELETE CASCADE
);

-- ============================================
-- ORDERS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS orders (
    orderId TEXT PRIMARY KEY,
    customerId TEXT NOT NULL,
    totalAmount REAL NOT NULL CHECK(totalAmount >= 0),
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED')),
    orderDate TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    shippingAddress TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customerId) REFERENCES customers(customerId) ON DELETE CASCADE
);

-- ============================================
-- ORDER_ITEMS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS order_items (
    orderId TEXT NOT NULL,
    productId TEXT NOT NULL,
    quantity INTEGER NOT NULL CHECK(quantity > 0),
    priceAtPurchase REAL NOT NULL CHECK(priceAtPurchase >= 0),
    PRIMARY KEY (orderId, productId),
    FOREIGN KEY (orderId) REFERENCES orders(orderId) ON DELETE CASCADE,
    FOREIGN KEY (productId) REFERENCES products(productId) ON DELETE SET NULL
);

-- ============================================
-- INDEXES (for query optimization)
-- ============================================
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_products_category ON products(category);
CREATE INDEX IF NOT EXISTS idx_products_vendorId ON products(vendorId);
CREATE INDEX IF NOT EXISTS idx_orders_customerId ON orders(customerId);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status);
CREATE INDEX IF NOT EXISTS idx_cart_items_cartId ON cart_items(cartId);
CREATE INDEX IF NOT EXISTS idx_order_items_orderId ON order_items(orderId);
