package io.github.arisnguyen.d2s.dsa.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("CircularArrayQueue")
class CircularArrayQueueTest {

    @Nested
    @DisplayName("construction")
    class Construction {
        @Test
        @DisplayName("starts empty with the requested capacity")
        void empty() {
            CircularArrayQueue<String> q = new CircularArrayQueue<>(3);
            assertTrue(q.isEmpty());
            assertFalse(q.isFull());
            assertEquals(3, q.capacity());
            assertEquals(3, q.remainingCapacity());
            assertEquals("[]", q.toString());
        }

        @Test
        @DisplayName("rejects capacity below 1")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> new CircularArrayQueue<>(0));
            assertThrows(IllegalArgumentException.class, () -> new CircularArrayQueue<>(-5));
        }
    }

    @Nested
    @DisplayName("FIFO behaviour")
    class Fifo {
        @Test
        @DisplayName("dequeues in arrival order")
        void order() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(3);
            q.enQueue(1);
            q.enQueue(2);
            q.enQueue(3);
            assertEquals(1, q.peek());
            assertEquals(1, q.deQueue());
            assertEquals(2, q.deQueue());
            assertEquals(3, q.deQueue());
            assertTrue(q.isEmpty());
        }

        @Test
        @DisplayName("wraps around the array many times without losing order")
        void wrapAround() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(3);
            q.enQueue(0);
            q.enQueue(1);
            for (int i = 2; i < 50; i++) {
                q.enQueue(i);
                assertEquals(i - 2, q.deQueue());
            }
            assertEquals("[48, 49]", q.toString());
            assertEquals(2, q.size());
        }

        @Test
        @DisplayName("accepts null elements")
        void nulls() {
            CircularArrayQueue<String> q = new CircularArrayQueue<>(2);
            q.enQueue(null);
            assertNull(q.peek());
            assertNull(q.deQueue());
            assertTrue(q.isEmpty());
        }
    }

    @Nested
    @DisplayName("bounds")
    class Bounds {
        @Test
        @DisplayName("enQueue on a full queue throws, offer returns false")
        void full() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(2);
            q.enQueue(1);
            assertTrue(q.offer(2));
            assertTrue(q.isFull());
            assertFalse(q.offer(3));
            assertThrows(IllegalStateException.class, () -> q.enQueue(3));
            assertEquals("[1, 2]", q.toString());
        }

        @Test
        @DisplayName("empty queue rejects peek and deQueue")
        void emptyAccess() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(1);
            assertThrows(NoSuchElementException.class, q::peek);
            assertThrows(NoSuchElementException.class, q::deQueue);
        }

        @Test
        @DisplayName("clear resets the ring so it can be refilled to capacity")
        void clear() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(3);
            q.enQueue(1);
            q.enQueue(2);
            q.deQueue();
            q.enQueue(3);
            q.enQueue(4);
            q.clear();
            assertTrue(q.isEmpty());
            q.enQueue(7);
            q.enQueue(8);
            q.enQueue(9);
            assertEquals("[7, 8, 9]", q.toString());
        }
    }

    @Nested
    @DisplayName("iteration")
    class Iteration {
        @Test
        @DisplayName("visits front to back across the wrap point")
        void order() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(3);
            q.enQueue(1);
            q.enQueue(2);
            q.enQueue(3);
            q.deQueue();
            q.enQueue(4);
            Iterator<Integer> it = q.iterator();
            assertEquals(2, it.next());
            assertEquals(3, it.next());
            assertEquals(4, it.next());
            assertFalse(it.hasNext());
            assertThrows(NoSuchElementException.class, it::next);
        }

        @Test
        @DisplayName("is fail-fast")
        void failFast() {
            CircularArrayQueue<Integer> q = new CircularArrayQueue<>(3);
            q.enQueue(1);
            q.enQueue(2);
            Iterator<Integer> it = q.iterator();
            it.next();
            q.deQueue();
            assertThrows(ConcurrentModificationException.class, it::next);
        }
    }
}
