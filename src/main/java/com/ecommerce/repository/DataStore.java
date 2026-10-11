package com.ecommerce.repository;

import com.ecommerce.model.*;
import java.util.*;

/**
 * DataStore - In-memory database simulation
 *
 * Dependency Inversion Principle (DIP):
 * Services depend on this repository via interfaces,
 * making it easy to swap to MySQL/MongoDB without changing business logic.
 *
 * Pre-loaded with sample data for student demo purposes.
 */
public class DataStore {

    private static DataStore instance;

    private Map<String, User> users = new HashMap<>();
    private Map<String, Product> products = new HashMap<>();
    private Map<String, Order> orders = new HashMap<>();

    // Private constructor - Singleton pattern
    private DataStore() {
        loadSampleData();
    }

    public static DataStore getInstance() {
        if (instance == null) {
            instance = new DataStore();
        }
        return instance;
    }

    private void loadSampleData() {
        // ---- USERS ----
        Customer customer = new Customer("U001", "john_doe", "john@email.com", "password123");
        customer.setAddress("123 Main Street, Kuala Lumpur");
        users.put("john_doe", customer);

        Vendor vendor = new Vendor("U002", "tech_store", "tech@store.com", "vendor123", "TechStore Pro");
        users.put("tech_store", vendor);

        Admin admin = new Admin("U003", "admin", "admin@store.com", "admin123");
        users.put("admin", admin);

        Vendor vendor2 = new Vendor("U004", "fashion_hub", "fashion@hub.com", "vendor123", "Fashion Hub");
        users.put("fashion_hub", vendor2);

        // ---- PRODUCTS ----
        // Electronics
        ElectronicsProduct macbook = new ElectronicsProduct("PROD001", "MacBook Pro 14\"",
                "Apple M3 Pro chip, 18GB RAM, 512GB SSD. The ultimate laptop for professionals.", 1999.99, 50, "U002");
        macbook.setImageUrl("https://store.storeimages.cdn-apple.com/4982/as-images.apple.com/is/mbp14-spacegray-select-202310");
        macbook.setWarrantyYears(1);

        ElectronicsProduct iphone = new ElectronicsProduct("PROD002", "iPhone 15 Pro",
                "Titanium design, A17 Pro chip, 48MP camera system. The most advanced iPhone ever.", 1099.99, 80, "U002");
        iphone.setImageUrl("https://store.storeimages.cdn-apple.com/4982/as-images.apple.com/is/iphone15pro-naturalblack-select");
        iphone.setWarrantyYears(1);

        ElectronicsProduct airpods = new ElectronicsProduct("PROD003", "AirPods Pro (2nd Gen)",
                "Active Noise Cancellation, Adaptive Audio, MagSafe Charging Case.", 249.99, 120, "U002");
        airpods.setImageUrl("https://store.storeimages.cdn-apple.com/4982/as-images.apple.com/is/MQD83");
        airpods.setWarrantyYears(1);

        ElectronicsProduct watch = new ElectronicsProduct("PROD004", "Apple Watch Series 9",
                "Advanced health sensors, Always-On Retina display, Carbon neutral.", 399.99, 60, "U002");
        watch.setImageUrl("");
        watch.setWarrantyYears(1);

        ElectronicsProduct ipad = new ElectronicsProduct("PROD005", "iPad Pro 12.9\"",
                "M2 chip, Liquid Retina XDR display, Thunderbolt connectivity.", 1099.99, 40, "U002");
        ipad.setWarrantyYears(1);

        // Clothing
        ClothingProduct shirt = new ClothingProduct("PROD006", "Classic White Oxford Shirt",
                "Premium 100% cotton, tailored fit, wrinkle-resistant.", 89.99, 200, "U004");
        shirt.setSize("M");

        ClothingProduct jacket = new ClothingProduct("PROD007", "Minimalist Tech Jacket",
                "Water-resistant, lightweight, zip pockets, perfect for travel.", 199.99, 75, "U004");
        jacket.setSize("L");

        // Digital
        DigitalProduct course = new DigitalProduct("PROD008", "Java Design Patterns Masterclass",
                "Complete guide to SOLID principles and GoF design patterns. 12 hours of video.", 49.99, 9999, "U002");

        // Add products to store
        products.put("PROD001", macbook);
        products.put("PROD002", iphone);
        products.put("PROD003", airpods);
        products.put("PROD004", watch);
        products.put("PROD005", ipad);
        products.put("PROD006", shirt);
        products.put("PROD007", jacket);
        products.put("PROD008", course);

        // Link products to vendor
        vendor.addProduct(macbook);
        vendor.addProduct(iphone);
        vendor.addProduct(airpods);
        vendor.addProduct(watch);
        vendor.addProduct(ipad);
        vendor.addProduct(course);
        vendor2.addProduct(shirt);
        vendor2.addProduct(jacket);
    }

    // ---- User Operations ----
    public User findByUsername(String username) { return users.get(username); }
    public void saveUser(User user) { users.put(user.getUsername(), user); }
    public Collection<User> getAllUsers() { return users.values(); }

    // ---- Product Operations ----
    public Product findProductById(String id) { return products.get(id); }
    public void saveProduct(Product product) { products.put(product.getProductId(), product); }
    public void deleteProduct(String id) { products.remove(id); }
    public Collection<Product> getAllProducts() { return products.values(); }

    // ---- Order Operations ----
    public Order findOrderById(String id) { return orders.get(id); }
    public void saveOrder(Order order) { orders.put(order.getOrderId(), order); }
    public Collection<Order> getAllOrders() { return orders.values(); }

    public List<Order> getOrdersByCustomer(String customerId) {
        List<Order> result = new ArrayList<>();
        for (Order o : orders.values()) {
            if (o.getCustomer().getCustomerId().equals(customerId)) {
                result.add(o);
            }
        }
        return result;
    }
}
