package io.github.arisnguyen.d2s.pattern.behavioral.observer;

import java.math.BigDecimal;

public final class ObserverMain {
    private ObserverMain() {
    }

    public static void main(String[] args) {
        OrderEventBus bus = new OrderEventBus(
                (observer, error) -> System.out.println("Observer failed: " + error.getMessage()));
        EmailNotificationService email = new EmailNotificationService();
        InventoryManagementService inventory = new InventoryManagementService();
        bus.subscribe(email);
        bus.subscribe(inventory);
        bus.subscribe(event -> {
            throw new IllegalStateException("analytics down");
        });

        bus.publish(OrderEvent.now("ORD-2026-001", OrderStatus.PAID, "customer@example.com", new BigDecimal("299.99")));
        bus.publish(OrderEvent.now("ORD-2026-002", OrderStatus.CANCELLED, "vip@example.com", new BigDecimal("150.00")));

        System.out.println("Emails sent: " + email.sentEmails());
        System.out.println("Inventory actions: " + inventory.inventoryActions());
    }
}
