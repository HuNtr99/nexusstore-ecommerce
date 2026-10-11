package com.ecommerce.pattern.observer;

import com.ecommerce.model.Order;

/**
 * OrderObserver Interface - Observer Pattern
 * Interface Segregation Principle (ISP):
 * Each observer only implements what it needs - the update() method.
 * No observer is forced to implement irrelevant methods.
 */
public interface OrderObserver {
    void update(Order order);
}
