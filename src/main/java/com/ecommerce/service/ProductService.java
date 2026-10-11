package com.ecommerce.service;

import com.ecommerce.model.*;
import com.ecommerce.pattern.factory.ProductFactoryRegistry;
import com.ecommerce.repository.interfaces.ProductRepository;
import com.ecommerce.repository.dao.ProductDAO;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ProductService - manages product catalog operations
 *
 * SRP: Only handles product-related business logic.
 * DIP: Depends on ProductRepository interface, not concrete DAO.
 * Factory Pattern: Uses ProductFactoryRegistry to create typed products.
 */
public class ProductService {

    private ProductRepository productRepository;

    /**
     * Constructor with dependency injection.
     */
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Default constructor - uses ProductDAO implementation.
     */
    public ProductService() {
        this(new ProductDAO());
    }

    public List<Product> getAllProducts() {
        return new ArrayList<>(productRepository.findAll());
    }

    public Product getProductById(String id) {
        return productRepository.findById(id);
    }

    public List<Product> searchProducts(String keyword) {
        return productRepository.searchByKeyword(keyword);
    }

    public List<Product> getProductsByCategory(String category) {
        return productRepository.findByCategory(category);
    }

    /**
     * Vendor adds product - uses Factory Pattern to create the right type
     */
    public Product addProduct(String category, String name, double price, String vendorId) {
        Product product = ProductFactoryRegistry.createProduct(category, name, price, vendorId);
        if (productRepository.save(product)) {
            System.out.println("[PRODUCT] Added: " + product.getName() + " [" + category + "]");
            return product;
        }
        System.err.println("[PRODUCT] Failed to add: " + name);
        return null;
    }

    public void updateProduct(String productId, String newName, double newPrice, int newStock) {
        Product p = productRepository.findById(productId);
        if (p != null) {
            p.setName(newName);
            p.setPrice(newPrice);
            p.updateStock(newStock);
            if (productRepository.update(p)) {
                System.out.println("[PRODUCT] Updated: " + newName);
            }
        }
    }

    public void deleteProduct(String productId) {
        if (productRepository.delete(productId)) {
            System.out.println("[PRODUCT] Deleted: " + productId);
        }
    }

    public List<Product> getProductsByVendor(String vendorId) {
        return productRepository.findByVendor(vendorId);
    }
}
