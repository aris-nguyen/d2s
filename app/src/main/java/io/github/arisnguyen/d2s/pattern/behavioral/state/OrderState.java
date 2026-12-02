package io.github.arisnguyen.d2s.pattern.behavioral.state;

/**
 * State pattern - the state participant, modelled as an enum because the set
 * of order states is closed and stateless.
 *
 * <p><b>Problem:</b> an order's allowed operations depend on where it is in
 * its lifecycle; scattering {@code if (status == ...)} checks across the code
 * base invites illegal transitions.
 *
 * <p><b>Participants:</b> {@link Order} (context) delegates every operation to
 * its current {@code OrderState} (state), which either returns the next state
 * or rejects the operation with an {@link IllegalOrderTransitionException}.
 *
 * <pre>
 * CREATED --pay--> PAID --ship--> SHIPPED --deliver--> DELIVERED
 *    |               |
 *    +----cancel-----+--> CANCELLED
 * </pre>
 *
 * <p><b>When not to use:</b> when states carry per-instance data (use state
 * classes instead of an enum), when there are only two states and a flag is
 * clear enough, or when transitions are configured at runtime (use a
 * table-driven state machine).
 */
public enum OrderState {
    CREATED {
        @Override
        OrderState pay() {
            return PAID;
        }

        @Override
        OrderState cancel() {
            return CANCELLED;
        }
    },
    PAID {
        @Override
        OrderState ship() {
            return SHIPPED;
        }

        @Override
        OrderState cancel() {
            return CANCELLED;
        }
    },
    SHIPPED {
        @Override
        OrderState deliver() {
            return DELIVERED;
        }
    },
    DELIVERED,
    CANCELLED;

    /** Operations a state may support. */
    public enum Action { PAY, SHIP, DELIVER, CANCEL }

    OrderState pay() {
        throw reject(Action.PAY);
    }

    OrderState ship() {
        throw reject(Action.SHIP);
    }

    OrderState deliver() {
        throw reject(Action.DELIVER);
    }

    OrderState cancel() {
        throw reject(Action.CANCEL);
    }

    /** Whether no further transition is possible. */
    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }

    /**
     * Applies an action to this state.
     *
     * @return the next state
     * @throws IllegalOrderTransitionException if the action is not allowed here
     */
    public OrderState apply(Action action) {
        return switch (java.util.Objects.requireNonNull(action, "action")) {
            case PAY -> pay();
            case SHIP -> ship();
            case DELIVER -> deliver();
            case CANCEL -> cancel();
        };
    }

    private IllegalOrderTransitionException reject(Action action) {
        return new IllegalOrderTransitionException(this, action);
    }
}
