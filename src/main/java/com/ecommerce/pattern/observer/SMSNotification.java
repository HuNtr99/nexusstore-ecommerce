package com.ecommerce.pattern.observer;

import com.ecommerce.model.Order;
import com.ecommerce.model.OrderStatus;

/**
 * SMSNotification - Concrete Observer 2
 * Single Responsibility: ONLY handles sending SMS notifications.
 */
public class SMSNotification implements OrderObserver {

    @Override
    public void update(Order order) {
        System.out.println("[SMS] Sent to " + order.getCustomerPhone()
                + ": Order " + order.getOrderId()
                + " is now " + order.getStatus());
    }
}
