package com.ecommerce.pattern.observer;

import com.ecommerce.model.Order;
import com.ecommerce.model.OrderItem;
import com.ecommerce.model.OrderStatus;

/**
 * InventoryManager - Concrete Observer 3
 * Single Responsibility: ONLY handles stock decrement when order is CONFIRMED.
 * Automatically triggered by Observer Pattern - Order does NOT call this directly.
 */
public class InventoryManager implements OrderObserver {

    @Override
    public void update(Order order) {
        if (OrderStatus.CONFIRMED.equals(order.getStatus())) {
            System.out.println("[INVENTORY] Updating stock for order: " + order.getOrderId());
            for (OrderItem item : order.getItems()) {
                item.getProduct().decrementStock(item.getQuantity());
                System.out.println("[INVENTORY] Decremented stock for: "
                        + item.getProduct().getName()
                        + " | Remaining: " + item.getProduct().getStock());
            }
        }
    }
}
