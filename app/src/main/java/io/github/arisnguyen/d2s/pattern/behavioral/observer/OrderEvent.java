package io.github.arisnguyen.d2s.pattern.behavioral.observer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Immutable fact describing that an order moved to a new status.
 *
 * @param orderId       business identifier of the order, never blank
 * @param status        the status the order has just entered
 * @param customerEmail address used by notification observers, never blank
 * @param totalAmount   order total, never negative
 * @param occurredAt    moment the change happened
 */
public record OrderEvent(String orderId, OrderStatus status, String customerEmail,
                         BigDecimal totalAmount, Instant occurredAt) {

    public OrderEvent {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(customerEmail, "customerEmail");
        Objects.requireNonNull(totalAmount, "totalAmount");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
        if (customerEmail.isBlank()) {
            throw new IllegalArgumentException("customerEmail must not be blank");
        }
        if (totalAmount.signum() < 0) {
            throw new IllegalArgumentException("totalAmount must not be negative: " + totalAmount);
        }
    }

    /** Convenience factory stamping the event with the current time. */
    public static OrderEvent now(String orderId, OrderStatus status, String customerEmail, BigDecimal totalAmount) {
        return new OrderEvent(orderId, status, customerEmail, totalAmount, Instant.now());
    }
}
