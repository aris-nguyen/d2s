package io.github.arisnguyen.d2s.pattern.behavioral.state;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("State: order lifecycle")
class StateTest {

    @Nested
    @DisplayName("legal transitions")
    class Legal {
        @Test
        @DisplayName("CREATED -> PAID -> SHIPPED -> DELIVERED")
        void happyPath() {
            Order order = new Order("ORD-HAPPY");
            assertEquals(OrderState.CREATED, order.state());

            order.pay();
            assertEquals(OrderState.PAID, order.state());
            order.ship();
            assertEquals(OrderState.SHIPPED, order.state());
            order.deliver();
            assertEquals(OrderState.DELIVERED, order.state());
            assertTrue(order.state().isTerminal());
        }

        @Test
        @DisplayName("an order can be cancelled before it ships")
        void cancelWhilePaid() {
            Order order = new Order("ORD-CANCEL");
            order.pay();
            order.cancel();

            assertEquals(OrderState.CANCELLED, order.state());
            assertThrows(IllegalOrderTransitionException.class, order::pay);
            assertThrows(IllegalOrderTransitionException.class, order::ship);
        }

        @Test
        @DisplayName("history records each successful transition")
        void history() {
            Order order = new Order("ORD-H");
            order.pay();
            order.cancel();

            assertEquals(List.of(
                    new Order.Transition(OrderState.CREATED, OrderState.PAID, OrderState.Action.PAY),
                    new Order.Transition(OrderState.PAID, OrderState.CANCELLED, OrderState.Action.CANCEL)),
                    order.history());
        }
    }

    @Nested
    @DisplayName("illegal transitions")
    class Illegal {
        @Test
        @DisplayName("cannot ship before payment, state stays unchanged")
        void shipBeforePay() {
            Order order = new Order("ORD-INVALID");

            IllegalOrderTransitionException ex = assertThrows(IllegalOrderTransitionException.class, order::ship);

            assertEquals(OrderState.CREATED, ex.from());
            assertEquals(OrderState.Action.SHIP, ex.action());
            assertEquals(OrderState.CREATED, order.state());
            assertTrue(order.history().isEmpty());
        }

        @Test
        @DisplayName("cannot cancel once shipped")
        void cancelAfterShip() {
            Order order = new Order("ORD-S");
            order.pay();
            order.ship();
            assertThrows(IllegalOrderTransitionException.class, order::cancel);
        }

        @Test
        @DisplayName("terminal states reject every action")
        void terminalStates() {
            for (OrderState terminal : List.of(OrderState.DELIVERED, OrderState.CANCELLED)) {
                for (OrderState.Action action : OrderState.Action.values()) {
                    assertThrows(IllegalOrderTransitionException.class, () -> terminal.apply(action));
                }
            }
        }

        @Test
        @DisplayName("blank id and null action are rejected")
        void validation() {
            assertThrows(IllegalArgumentException.class, () -> new Order(" "));
            assertThrows(NullPointerException.class, () -> new Order(null));
            assertThrows(NullPointerException.class, () -> OrderState.CREATED.apply(null));
        }
    }
}
