package io.github.arisnguyen.d2s.pattern.behavioral.state;

import java.util.Objects;

/** Domain exception raised when an order operation is not allowed in its current state. */
public final class IllegalOrderTransitionException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    private final OrderState from;
    private final OrderState.Action action;

    public IllegalOrderTransitionException(OrderState from, OrderState.Action action) {
        super("Cannot " + Objects.requireNonNull(action, "action").name().toLowerCase()
                + " an order that is " + Objects.requireNonNull(from, "from"));
        this.from = from;
        this.action = action;
    }

    /** State the order was in when the action was rejected. */
    public OrderState from() {
        return from;
    }

    /** The rejected action. */
    public OrderState.Action action() {
        return action;
    }
}
