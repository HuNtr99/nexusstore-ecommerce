package com.ecommerce.pattern.observer;

import com.ecommerce.model.Order;

/**
 * EmailNotification - Concrete Observer 1
 * Single Responsibility: ONLY handles sending email notifications.
 * Automatically triggered when Order status changes.
 */
public class EmailNotification implements OrderObserver {

    @Override
    public void update(Order order) {
        System.out.println("[EMAIL] Sent to " + order.getCustomerEmail()
                + ": Your order " + order.getOrderId()
                + " is now " + order.getStatus());
    }
}
