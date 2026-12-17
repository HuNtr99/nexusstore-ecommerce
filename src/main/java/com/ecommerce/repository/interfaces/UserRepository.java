package com.ecommerce.repository.interfaces;

import com.ecommerce.model.User;
import java.util.List;

/**
 * UserRepository - Data access abstraction for User entities
 *
 * Dependency Inversion Principle:
 * Services depend on this interface, not concrete DAO implementations.
 * Allows easy swapping between implementations (JDBC, Hibernate, etc.)
 */
public interface UserRepository {

    /**
     * Find user by username.
     * @param username the username to search for
     * @return User object if found, null otherwise
     */
    User findByUsername(String username);

    /**
     * Find user by userId.
     * @param userId the user ID to search for
     * @return User object if found, null otherwise
     */
    User findById(String userId);

    /**
     * Find all users, ordered by username.
     */
    List<User> findAll();

    /**
     * Change a user's role (customer, vendor or admin).
     * @return true if successful, false otherwise
     */
    boolean updateRole(String userId, String newRole);

    /**
     * Save or update a user.
     * @param user the user object to save
     * @return true if successful, false otherwise
     */
    boolean save(User user);

    /**
     * Update an existing user.
     * @param user the user object with updated data
     * @return true if successful, false otherwise
     */
    boolean update(User user);

    /**
     * Delete a user.
     * @param userId the user ID to delete
     * @return true if successful, false otherwise
     */
    boolean delete(String userId);

    /**
     * Check if a user exists.
     * @param username the username to check
     * @return true if user exists, false otherwise
     */
    boolean existsByUsername(String username);
}
