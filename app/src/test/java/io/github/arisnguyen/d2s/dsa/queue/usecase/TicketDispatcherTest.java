package io.github.arisnguyen.d2s.dsa.queue.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Ticket dispatcher use case")
class TicketDispatcherTest {

    @Nested
    @DisplayName("ordering")
    class Ordering {
        @Test
        @DisplayName("serves tickets in arrival order")
        void fifo() {
            TicketDispatcher d = new TicketDispatcher(5);
            d.submit("a", "s1");
            d.submit("b", "s2");
            assertEquals(1, d.peekNext().orElseThrow().id());
            Assignment first = d.dispatchNext("agent").orElseThrow();
            assertEquals("a", first.ticket().customer());
            assertEquals("agent", first.agent());
            assertEquals("b", d.dispatchNext("agent").orElseThrow().ticket().customer());
            assertTrue(d.dispatchNext("agent").isEmpty());
            assertTrue(d.peekNext().isEmpty());
        }

        @Test
        @DisplayName("order is preserved when a burst spills into overflow")
        void overflowOrder() {
            TicketDispatcher d = new TicketDispatcher(2);
            for (int i = 1; i <= 6; i++) {
                d.submit("c" + i, "s");
            }
            assertEquals(6, d.waitingCount());
            assertEquals(4, d.overflowCount());
            for (long expected = 1; expected <= 6; expected++) {
                assertEquals(expected, d.dispatchNext("x").orElseThrow().ticket().id());
            }
            assertEquals(0, d.waitingCount());
        }

        @Test
        @DisplayName("a ticket arriving while overflow is non-empty queues behind it")
        void noQueueJumping() {
            TicketDispatcher d = new TicketDispatcher(1);
            d.submit("a", "s");
            d.submit("b", "s");
            d.dispatchNext("x"); // a leaves, b is promoted to intake
            d.submit("c", "s");
            assertEquals("b", d.dispatchNext("x").orElseThrow().ticket().customer());
            assertEquals("c", d.dispatchNext("x").orElseThrow().ticket().customer());
        }
    }

    @Nested
    @DisplayName("validation")
    class Validation {
        @Test
        @DisplayName("rejects invalid tickets, agents and capacity")
        void invalid() {
            TicketDispatcher d = new TicketDispatcher(1);
            assertThrows(IllegalArgumentException.class, () -> d.submit(" ", "s"));
            assertThrows(IllegalArgumentException.class, () -> d.submit("c", ""));
            assertThrows(NullPointerException.class, () -> d.submit(null, "s"));
            assertThrows(NullPointerException.class, () -> d.dispatchNext(null));
            assertThrows(IllegalArgumentException.class, () -> new TicketDispatcher(0));
            assertThrows(IllegalArgumentException.class, () -> new Assignment(new Ticket(1, "c", "s"), " "));
        }

        @Test
        @DisplayName("failed submit does not consume a ticket id")
        void idNotConsumed() {
            TicketDispatcher d = new TicketDispatcher(2);
            assertThrows(IllegalArgumentException.class, () -> d.submit("", "s"));
            assertEquals(1, d.submit("ok", "s").id());
        }
    }
}
