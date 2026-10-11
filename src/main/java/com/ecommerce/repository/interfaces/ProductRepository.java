package com.ecommerce.repository.interfaces;

import com.ecommerce.model.Product;
import java.util.Collection;
import java.util.List;

/**
 * ProductRepository - Data access abstraction for Product entities
 *
 * Supports polymorphic product types:
 * - ElectronicsProduct (with warranty)
 * - ClothingProduct (with size)
 * - DigitalProduct (with download URL)
 */
public interface ProductRepository {

    /**
     * Find product by ID.
     * @param productId the product ID to search for
     * @return Product object if found, null otherwise
     */
    Product findById(String productId);

    /**
     * Get all products.
     * @return collection of all products
     */
    Collection<Product> findAll();

    /**
     * Find products by category.
     * @param category the category (Electronics, Clothing, Digital)
     * @return list of products in the category
     */
    List<Product> findByCategory(String category);

    /**
     * Find products by vendor.
     * @param vendorId the vendor ID
     * @return list of products from the vendor
     */
    List<Product> findByVendor(String vendorId);

    /**
     * Search products by keyword in name or description.
     * @param keyword the search keyword
     * @return list of matching products
     */
    List<Product> searchByKeyword(String keyword);

    /**
     * Save a new product.
     * @param product the product to save
     * @return true if successful, false otherwise
     */
    boolean save(Product product);

    /**
     * Update an existing product.
     * @param product the product with updated data
     * @return true if successful, false otherwise
     */
    boolean update(Product product);

    /**
     * Delete a product.
     * @param productId the product ID to delete
     * @return true if successful, false otherwise
     */
    boolean delete(String productId);

    /**
     * Update product stock.
     * @param productId the product ID
     * @param newStock the new stock quantity
     * @return true if successful, false otherwise
     */
    boolean updateStock(String productId, int newStock);

    /**
     * Check if product exists.
     * @param productId the product ID to check
     * @return true if product exists, false otherwise
     */
    boolean exists(String productId);
}
