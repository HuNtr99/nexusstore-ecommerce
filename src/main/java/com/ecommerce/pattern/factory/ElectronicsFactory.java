package com.ecommerce.pattern.factory;

import com.ecommerce.model.ElectronicsProduct;
import com.ecommerce.model.Product;

/**
 * ElectronicsFactory — Concrete Factory 1
 * Creates ElectronicsProduct instances.
 */
public class ElectronicsFactory extends ProductFactory {
    private String vendorId;

    public ElectronicsFactory(String vendorId) {
        this.vendorId = vendorId;
    }

    @Override
    public Product createProduct(String name, double price) {
        String id = "ELEC-" + System.currentTimeMillis();
        return new ElectronicsProduct(id, name, name + " - Electronics", price, 50, vendorId);
    }
}
