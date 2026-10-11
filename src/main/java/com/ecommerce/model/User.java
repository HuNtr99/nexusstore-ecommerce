package com.ecommerce.model;

/**
 * Base User class - Parent of Customer, Vendor, Admin
 * Demonstrates: Inheritance + Liskov Substitution Principle (LSP)
 */
public abstract class User {
    private String userId;
    private String username;
    private String email;
    private String password;
    private String address;
    private String userType; // "customer", "vendor", "admin"

    public User(String userId, String username, String email, String password, String userType) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.password = password;
        this.userType = userType;
    }

    public void register() {
        System.out.println("User registered: " + username);
    }

    public boolean login(String inputPassword) {
        return this.password.equals(inputPassword);
    }

    public void updateProfile(String newEmail, String newAddress) {
        this.email = newEmail;
        this.address = newAddress;
    }

    // Getters and Setters
    public String getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getAddress() { return address; }
    public String getUserType() { return userType; }

    public void setAddress(String address) { this.address = address; }
    public void setEmail(String email) { this.email = email; }
}
