package io.github.arisnguyen.d2s.pattern.behavioral.observer;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Observer pattern - the subject: an in-process event bus for order events.
 *
 * <p><b>Problem:</b> placing, paying or cancelling an order must trigger e-mails,
 * stock changes, analytics and so on, without the order code knowing any of them.
 *
 * <p><b>Participants:</b> {@code OrderEventBus} (subject), {@link OrderObserver}
 * (observer), {@link OrderEvent} (typed event payload), {@link Subscription}
 * (handle used to unsubscribe), {@link EmailNotificationService} and
 * {@link InventoryManagementService} (concrete observers).
 *
 * <p><b>Guarantees:</b> observers are called in subscription order on the
 * publisher's thread; a failing observer never prevents the others from being
 * notified - its exception is routed to the failure handler. The bus is
 * thread-safe (copy-on-write subscriber list).
 *
 * <p><b>When not to use:</b> when delivery must be durable, asynchronous or
 * cross-process (use a message broker), or when exactly one collaborator needs
 * the result (call it directly).
 */
public final class OrderEventBus {

    /** Handle returned by {@link #subscribe}; closing it unsubscribes. */
    public interface Subscription extends AutoCloseable {
        /** Removes the observer; calling it more than once is harmless. */
        @Override
        void close();
    }

    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();
    private final BiConsumer<OrderObserver, RuntimeException> failureHandler;

    /** Creates a bus that silently ignores observer failures. */
    public OrderEventBus() {
        this((observer, error) -> { });
    }

    /**
     * @param failureHandler invoked with the observer and the exception it threw
     */
    public OrderEventBus(BiConsumer<OrderObserver, RuntimeException> failureHandler) {
        this.failureHandler = Objects.requireNonNull(failureHandler, "failureHandler");
    }

    /**
     * Registers an observer. The same instance subscribed twice is notified twice.
     *
     * @return a handle that removes this registration
     */
    public Subscription subscribe(OrderObserver observer) {
        Objects.requireNonNull(observer, "observer");
        observers.add(observer);
        return () -> observers.remove(observer);
    }

    /**
     * Removes one registration of the observer.
     *
     * @return {@code true} if it was registered
     */
    public boolean unsubscribe(OrderObserver observer) {
        Objects.requireNonNull(observer, "observer");
        return observers.remove(observer);
    }

    /** Number of current registrations. */
    public int subscriberCount() {
        return observers.size();
    }

    /**
     * Delivers the event to every observer, isolating failures.
     *
     * @return the number of observers that handled the event successfully
     */
    public int publish(OrderEvent event) {
        Objects.requireNonNull(event, "event");
        int delivered = 0;
        for (OrderObserver observer : observers) {
            try {
                observer.onOrderEvent(event);
                delivered++;
            } catch (RuntimeException e) {
                failureHandler.accept(observer, e);
            }
        }
        return delivered;
    }
}
