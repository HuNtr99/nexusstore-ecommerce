package com.ecommerce.pattern.factory;

import com.ecommerce.model.DigitalProduct;
import com.ecommerce.model.Product;

/**
 * DigitalFactory — Concrete Factory 3
 * Creates DigitalProduct instances.
 */
public class DigitalFactory extends ProductFactory {
    private String vendorId;

    public DigitalFactory(String vendorId) { this.vendorId = vendorId; }

    @Override
    public Product createProduct(String name, double price) {
        String id = "DGTL-" + System.currentTimeMillis();
        return new DigitalProduct(id, name, name + " - Digital", price, 999, vendorId);
    }
}
