package com.ecommerce.service;

import com.ecommerce.model.User;
import com.ecommerce.repository.interfaces.UserRepository;
import com.ecommerce.repository.dao.UserDAO;
import java.util.List;

/**
 * AuthService - handles login/logout authentication
 *
 * Single Responsibility Principle (SRP):
 * ONLY responsible for authentication.
 * Does NOT handle business logic, DB queries, or notifications.
 *
 * Dependency Inversion Principle (DIP):
 * Depends on UserRepository interface, not a concrete DAO.
 *
 * Returns the authenticated User so the controller can redirect
 * based on user role (customer / vendor / admin).
 */
public class AuthService {

    private UserRepository userRepository;

    /**
     * Constructor with dependency injection.
     * Allows for testing with mock repositories.
     */
    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Default constructor - uses UserDAO implementation.
     */
    public AuthService() {
        this(new UserDAO());
    }

    /**
     * Login: validates credentials, returns User on success, null on failure.
     * Role-based redirect is handled by the UI layer based on user.getUserType().
     */
    public User login(String username, String password) {
        User user = userRepository.findByUsername(username);
        if (user != null && user.login(password)) {
            System.out.println("[AUTH] Login successful: " + username + " [" + user.getUserType() + "]");
            return user;
        }
        System.out.println("[AUTH] Login failed for: " + username);
        return null;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Changes a user's role. Returns an error message, or null on success.
     */
    public String changeRole(User admin, String username, String newRole) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return "User not found";
        }
        if (user.getUsername().equals(admin.getUsername())) {
            return "You cannot change your own role";
        }
        return userRepository.updateRole(user.getUserId(), newRole) ? null : "Invalid role";
    }

    /**
     * Register a new customer account.
     * Returns false if username already taken.
     */
    public boolean register(String username, String email, String password, String address) {
        if (userRepository.existsByUsername(username)) {
            System.out.println("[AUTH] Registration failed: username '" + username + "' already exists.");
            return false;
        }
        String userId = "U" + System.currentTimeMillis();
        com.ecommerce.model.Customer newCustomer = new com.ecommerce.model.Customer(userId, username, email, password);
        newCustomer.setAddress(address);
        if (userRepository.save(newCustomer)) {
            System.out.println("[AUTH] New customer registered: " + username);
            return true;
        }
        System.out.println("[AUTH] Registration failed: database error");
        return false;
    }
}
