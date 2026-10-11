package com.ecommerce.repository.dao;

import com.ecommerce.database.DatabaseConnection;
import com.ecommerce.model.*;
import com.ecommerce.repository.interfaces.ProductRepository;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ProductDAO - JDBC Implementation of ProductRepository
 *
 * Handles polymorphic product types:
 * - Product (base)
 * - ElectronicsProduct (with warranty)
 * - ClothingProduct (with size)
 * - DigitalProduct (with download URL)
 *
 * Single Responsibility: Only handles product CRUD operations.
 */
public class ProductDAO implements ProductRepository {

    @Override
    public Product findById(String productId) {
        String sql = "SELECT * FROM products WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, productId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return hydrateProduct(conn, rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding product by ID: " + e.getMessage());
        }
        return null;
    }

    @Override
    public Collection<Product> findAll() {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT * FROM products";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                products.add(hydrateProduct(conn, rs));
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding all products: " + e.getMessage());
        }
        return products;
    }

    @Override
    public List<Product> findByCategory(String category) {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE category = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, category);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    products.add(hydrateProduct(conn, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding products by category: " + e.getMessage());
        }
        return products;
    }

    @Override
    public List<Product> findByVendor(String vendorId) {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE vendorId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, vendorId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    products.add(hydrateProduct(conn, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error finding products by vendor: " + e.getMessage());
        }
        return products;
    }

    @Override
    public List<Product> searchByKeyword(String keyword) {
        List<Product> products = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE LOWER(name) LIKE LOWER(?) OR LOWER(description) LIKE LOWER(?) OR LOWER(category) LIKE LOWER(?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            String searchTerm = "%" + keyword + "%";
            pstmt.setString(1, searchTerm);
            pstmt.setString(2, searchTerm);
            pstmt.setString(3, searchTerm);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    products.add(hydrateProduct(conn, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error searching products: " + e.getMessage());
        }
        return products;
    }

    @Override
    public boolean save(Product product) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // Insert into products table
            String productSql = "INSERT INTO products (productId, name, description, price, stock, category, vendorId, imageUrl) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(productSql)) {
                pstmt.setString(1, product.getProductId());
                pstmt.setString(2, product.getName());
                pstmt.setString(3, product.getDescription());
                pstmt.setDouble(4, product.getPrice());
                pstmt.setInt(5, product.getStock());
                pstmt.setString(6, product.getCategory());
                pstmt.setString(7, product.getVendorId());
                pstmt.setString(8, product.getImageUrl());
                pstmt.executeUpdate();
            }

            // Insert into type-specific table
            if (product instanceof ElectronicsProduct) {
                ElectronicsProduct elec = (ElectronicsProduct) product;
                String elecSql = "INSERT INTO electronics_products (productId, warrantyYears) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(elecSql)) {
                    pstmt.setString(1, product.getProductId());
                    pstmt.setInt(2, elec.getWarrantyYears());
                    pstmt.executeUpdate();
                }
            } else if (product instanceof ClothingProduct) {
                ClothingProduct cloth = (ClothingProduct) product;
                String clothSql = "INSERT INTO clothing_products (productId, size) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(clothSql)) {
                    pstmt.setString(1, product.getProductId());
                    pstmt.setString(2, cloth.getSize());
                    pstmt.executeUpdate();
                }
            } else if (product instanceof DigitalProduct) {
                DigitalProduct digital = (DigitalProduct) product;
                String digitalSql = "INSERT INTO digital_products (productId, downloadUrl) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(digitalSql)) {
                    pstmt.setString(1, product.getProductId());
                    pstmt.setString(2, digital.getDownloadUrl());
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
            System.err.println("[DAO] Error saving product: " + e.getMessage());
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
    public boolean update(Product product) {
        String sql = "UPDATE products SET name = ?, description = ?, price = ?, stock = ?, imageUrl = ? WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, product.getName());
            pstmt.setString(2, product.getDescription());
            pstmt.setDouble(3, product.getPrice());
            pstmt.setInt(4, product.getStock());
            pstmt.setString(5, product.getImageUrl());
            pstmt.setString(6, product.getProductId());

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error updating product: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean delete(String productId) {
        String sql = "DELETE FROM products WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, productId);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error deleting product: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean updateStock(String productId, int newStock) {
        String sql = "UPDATE products SET stock = ? WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, newStock);
            pstmt.setString(2, productId);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            System.err.println("[DAO] Error updating stock: " + e.getMessage());
        }
        return false;
    }

    @Override
    public boolean exists(String productId) {
        String sql = "SELECT COUNT(*) FROM products WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, productId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DAO] Error checking product existence: " + e.getMessage());
        }
        return false;
    }

    /**
     * Hydrate a Product object from ResultSet.
     * Handles polymorphic types based on category.
     */
    private Product hydrateProduct(Connection conn, ResultSet rs) throws SQLException {
        String productId = rs.getString("productId");
        String name = rs.getString("name");
        String description = rs.getString("description");
        double price = rs.getDouble("price");
        int stock = rs.getInt("stock");
        String category = rs.getString("category");
        String vendorId = rs.getString("vendorId");
        String imageUrl = rs.getString("imageUrl");

        Product product = null;

        if ("Electronics".equals(category)) {
            int warranty = getElectronicsWarranty(productId);
            product = new ElectronicsProduct(productId, name, description, price, stock, vendorId);
            product.setImageUrl(imageUrl);
            ((ElectronicsProduct) product).setWarrantyYears(warranty);
        } else if ("Clothing".equals(category)) {
            String size = getClothingSize(productId);
            product = new ClothingProduct(productId, name, description, price, stock, vendorId);
            product.setImageUrl(imageUrl);
            ((ClothingProduct) product).setSize(size);
        } else if ("Digital".equals(category)) {
            String downloadUrl = getDigitalDownloadUrl(productId);
            product = new DigitalProduct(productId, name, description, price, stock, vendorId);
            product.setImageUrl(imageUrl);
            ((DigitalProduct) product).setDownloadUrl(downloadUrl);
        } else {
            product = new Product(productId, name, description, price, stock, category, vendorId);
            product.setImageUrl(imageUrl);
        }

        return product;
    }

    private int getElectronicsWarranty(String productId) throws SQLException {
        String sql = "SELECT warrantyYears FROM electronics_products WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("warrantyYears");
                }
            }
        }
        return 1; // Default warranty
    }

    private String getClothingSize(String productId) throws SQLException {
        String sql = "SELECT size FROM clothing_products WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("size");
                }
            }
        }
        return "M"; // Default size
    }

    private String getDigitalDownloadUrl(String productId) throws SQLException {
        String sql = "SELECT downloadUrl FROM digital_products WHERE productId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("downloadUrl");
                }
            }
        }
        return ""; // Default empty URL
    }
}
