package io.github.arisnguyen.d2s.pattern.behavioral.observer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Observer: order event bus")
class ObserverTest {

    private final List<String> failures = new ArrayList<>();
    private OrderEventBus bus;
    private EmailNotificationService email;
    private InventoryManagementService inventory;

    private static OrderEvent event(String id, OrderStatus status) {
        return OrderEvent.now(id, status, "test@domain.com", new BigDecimal("100.00"));
    }

    @BeforeEach
    void setUp() {
        bus = new OrderEventBus((observer, error) -> failures.add(error.getMessage()));
        email = new EmailNotificationService();
        inventory = new InventoryManagementService();
        bus.subscribe(email);
        bus.subscribe(inventory);
    }

    @Nested
    @DisplayName("publishing")
    class Publishing {
        @Test
        @DisplayName("paid event reaches every observer")
        void paidNotifiesBoth() {
            assertEquals(2, bus.publish(event("ORD-1", OrderStatus.PAID)));

            assertTrue(email.sentEmails().get(0).contains("ORD-1 status is now PAID"));
            assertEquals(List.of("Hold stock for order: ORD-1"), inventory.inventoryActions());
        }

        @Test
        @DisplayName("inventory ignores statuses it does not care about")
        void inventoryIgnoresShipped() {
            bus.publish(event("ORD-1", OrderStatus.SHIPPED));
            assertTrue(inventory.inventoryActions().isEmpty());
            assertEquals(1, email.sentEmails().size());
        }
    }

    @Nested
    @DisplayName("unsubscribing")
    class Unsubscribing {
        @Test
        @DisplayName("unsubscribed observer stops receiving events")
        void unsubscribe() {
            assertTrue(bus.unsubscribe(inventory));
            assertFalse(bus.unsubscribe(inventory));

            bus.publish(event("ORD-2", OrderStatus.CANCELLED));

            assertEquals(1, email.sentEmails().size());
            assertTrue(inventory.inventoryActions().isEmpty());
        }

        @Test
        @DisplayName("closing a subscription handle removes the observer")
        void closeHandle() {
            List<OrderEvent> seen = new ArrayList<>();
            OrderEventBus.Subscription sub = bus.subscribe(seen::add);
            sub.close();
            sub.close();

            bus.publish(event("ORD-3", OrderStatus.PAID));

            assertTrue(seen.isEmpty());
            assertEquals(2, bus.subscriberCount());
        }
    }

    @Nested
    @DisplayName("failure isolation")
    class FailureIsolation {
        @Test
        @DisplayName("a throwing observer does not stop later observers")
        void isolated() {
            OrderEventBus local = new OrderEventBus((o, e) -> failures.add(e.getMessage()));
            local.subscribe(e -> {
                throw new IllegalStateException("boom");
            });
            local.subscribe(email);

            int delivered = local.publish(event("ORD-4", OrderStatus.PAID));

            assertEquals(1, delivered);
            assertEquals(List.of("boom"), failures);
            assertEquals(1, email.sentEmails().size());
        }

        @Test
        @DisplayName("an observer unsubscribing during delivery is safe")
        void selfUnsubscribe() {
            OrderObserver[] once = new OrderObserver[1];
            once[0] = e -> bus.unsubscribe(once[0]);
            bus.subscribe(once[0]);

            bus.publish(event("ORD-5", OrderStatus.PAID));

            assertEquals(2, bus.subscriberCount());
        }
    }

    @Nested
    @DisplayName("validation")
    class Validation {
        @Test
        @DisplayName("null and invalid arguments are rejected")
        void rejects() {
            assertThrows(NullPointerException.class, () -> bus.subscribe(null));
            assertThrows(NullPointerException.class, () -> bus.publish(null));
            assertThrows(NullPointerException.class, () -> new OrderEventBus(null));
            assertThrows(IllegalArgumentException.class,
                    () -> OrderEvent.now(" ", OrderStatus.PAID, "a@b.c", BigDecimal.ONE));
            assertThrows(IllegalArgumentException.class,
                    () -> OrderEvent.now("X", OrderStatus.PAID, "a@b.c", new BigDecimal("-1")));
        }
    }
}
