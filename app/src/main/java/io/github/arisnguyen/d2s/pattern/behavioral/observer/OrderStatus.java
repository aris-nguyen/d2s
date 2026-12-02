package io.github.arisnguyen.d2s.pattern.behavioral.observer;

/** Lifecycle status carried by an {@link OrderEvent}. */
public enum OrderStatus {
    PLACED,
    PAID,
    SHIPPED,
    DELIVERED,
    CANCELLED
}
