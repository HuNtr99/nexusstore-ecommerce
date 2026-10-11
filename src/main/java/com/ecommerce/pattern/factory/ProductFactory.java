package com.ecommerce.pattern.factory;

import com.ecommerce.model.Product;

/**
 * ProductFactory - Abstract Factory (Factory Method Pattern)
 *
 * Open/Closed Principle (OCP):
 * New product types (e.g., FurnitureProduct) can be added by creating
 * a new factory class WITHOUT modifying this abstract class.
 *
 * Single Responsibility: Each factory ONLY creates one type of product.
 */
public abstract class ProductFactory {

    // Factory Method - subclasses override this
    public abstract Product createProduct(String name, double price);

    // Template method: registers and returns the product
    public Product registerProduct(String name, double price) {
        Product product = createProduct(name, price);
        System.out.println("[FACTORY] Product registered: " + product.getDetails());
        return product;
    }
}
