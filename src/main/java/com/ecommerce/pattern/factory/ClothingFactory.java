package com.ecommerce.pattern.factory;

import com.ecommerce.model.ClothingProduct;
import com.ecommerce.model.Product;

/**
 * ClothingFactory — Concrete Factory 2
 * Creates ClothingProduct instances.
 */
public class ClothingFactory extends ProductFactory {
    private String vendorId;

    public ClothingFactory(String vendorId) { this.vendorId = vendorId; }

    @Override
    public Product createProduct(String name, double price) {
        String id = "CLTH-" + System.currentTimeMillis();
        return new ClothingProduct(id, name, name + " - Clothing", price, 100, vendorId);
    }
}
