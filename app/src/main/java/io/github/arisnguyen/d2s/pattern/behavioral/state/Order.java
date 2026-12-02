package io.github.arisnguyen.d2s.pattern.behavioral.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * State pattern - the context. An order that starts {@link OrderState#CREATED}
 * and records every successful transition so it can be audited.
 *
 * <p>Not thread-safe; callers coordinate access (for example with optimistic
 * locking at the persistence layer).
 */
public final class Order {

    /** One audited state change. */
    public record Transition(OrderState from, OrderState to, OrderState.Action action) { }

    private final String orderId;
    private final List<Transition> history = new ArrayList<>();
    private OrderState state = OrderState.CREATED;

    public Order(String orderId) {
        Objects.requireNonNull(orderId, "orderId");
        if (orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
        this.orderId = orderId;
    }

    public String orderId() {
        return orderId;
    }

    public OrderState state() {
        return state;
    }

    /** Unmodifiable copy of the transitions applied so far, oldest first. */
    public List<Transition> history() {
        return List.copyOf(history);
    }

    public void pay() {
        apply(OrderState.Action.PAY);
    }

    public void ship() {
        apply(OrderState.Action.SHIP);
    }

    public void deliver() {
        apply(OrderState.Action.DELIVER);
    }

    public void cancel() {
        apply(OrderState.Action.CANCEL);
    }

    /**
     * @throws IllegalOrderTransitionException if the action is illegal; the order is left unchanged
     */
    private void apply(OrderState.Action action) {
        OrderState next = state.apply(action);
        history.add(new Transition(state, next, action));
        state = next;
    }
}
