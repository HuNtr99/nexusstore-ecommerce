package com.ecommerce.pattern.factory;

import com.ecommerce.model.Product;

/**
 * ProductFactoryRegistry - resolves the correct factory by category type
 *
 * This is where "Factory Selection Logic" lives - as mentioned in the docs.
 * The controller calls this, not the factories directly.
 */
public class ProductFactoryRegistry {

    /**
     * Returns a ProductFactory based on the category string.
     * To add a new product type: just add a new "else if" here and create a new Factory class.
     */
    public static ProductFactory getFactory(String category, String vendorId) {
        switch (category.toLowerCase()) {
            case "electronics":
                return new ElectronicsFactory(vendorId);
            case "clothing":
                return new ClothingFactory(vendorId);
            case "digital":
                return new DigitalFactory(vendorId);
            default:
                throw new IllegalArgumentException("Unknown product category: " + category);
        }
    }

    /**
     * Convenience method: create product directly by category
     */
    public static Product createProduct(String category, String name, double price, String vendorId) {
        ProductFactory factory = getFactory(category, vendorId);
        return factory.registerProduct(name, price);
    }
}
