package io.github.arisnguyen.d2s.pattern.behavioral.observer;

/**
 * Subscriber contract for order events. Implementations should be quick and
 * must not assume any ordering relative to other observers.
 */
@FunctionalInterface
public interface OrderObserver {

    /**
     * Reacts to an order status change.
     *
     * @param event the event, never {@code null}
     */
    void onOrderEvent(OrderEvent event);
}
