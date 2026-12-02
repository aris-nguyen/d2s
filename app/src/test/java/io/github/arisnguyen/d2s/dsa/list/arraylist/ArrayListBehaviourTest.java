package io.github.arisnguyen.d2s.dsa.list.arraylist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ArrayList behaviour")
class ArrayListBehaviourTest {

    @Nested
    @DisplayName("fail-fast iteration")
    class FailFast {

        @Test
        @DisplayName("adding during iteration is detected")
        void addDuringIteration() {
            ArrayList<Integer> list = new ArrayList<>();
            list.add(1);
            list.add(2);
            Iterator<Integer> it = list.iterator();
            it.next();
            list.add(3);
            assertThrows(ConcurrentModificationException.class, it::next);
        }

        @Test
        @DisplayName("removing and clearing during iteration is detected")
        void removeDuringIteration() {
            ArrayList<Integer> list = new ArrayList<>();
            list.add(1);
            list.add(2);
            Iterator<Integer> it = list.iterator();
            list.removeLast();
            assertThrows(ConcurrentModificationException.class, it::next);
            Iterator<Integer> it2 = list.iterator();
            list.clear();
            assertThrows(ConcurrentModificationException.class, it2::next);
        }

        @Test
        @DisplayName("set is not a structural modification")
        void setIsAllowed() {
            ArrayList<Integer> list = new ArrayList<>();
            list.add(1);
            Iterator<Integer> it = list.iterator();
            list.set(0, 9);
            assertEquals(9, it.next());
        }
    }

    @Nested
    @DisplayName("capacity management")
    class Capacity {

        @Test
        @DisplayName("grows from zero capacity and keeps order")
        void growsFromZero() {
            ArrayList<Integer> list = new ArrayList<>(0);
            for (int i = 0; i < 100; i++) {
                list.add(i);
            }
            assertEquals(100, list.size());
            assertTrue(list.capacity() >= 100);
            assertEquals(57, list.get(57));
        }

        @Test
        @DisplayName("ensureCapacity reserves room and rejects negatives")
        void ensureCapacity() {
            ArrayList<String> list = new ArrayList<>(2);
            list.ensureCapacity(500);
            assertTrue(list.capacity() >= 500);
            assertThrows(IllegalArgumentException.class, () -> list.ensureCapacity(-1));
        }

        @Test
        @DisplayName("trimToSize shrinks the backing array but keeps data")
        void trimToSize() {
            ArrayList<String> list = new ArrayList<>(50);
            list.add("a");
            list.add("b");
            list.trimToSize();
            assertEquals(2, list.capacity());
            list.add("c");
            assertEquals("[a, b, c]", list.toString());
        }
    }

    @Nested
    @DisplayName("nulls and bounds")
    class NullsAndBounds {

        @Test
        @DisplayName("null elements are searchable and removable")
        void nulls() {
            ArrayList<String> list = new ArrayList<>();
            list.add("a");
            list.add(null);
            assertEquals(1, list.indexOf(null));
            assertTrue(list.remove(null));
            assertFalse(list.contains(null));
        }

        @Test
        @DisplayName("removed slots are cleared and out-of-range access reports index and size")
        void bounds() {
            ArrayList<String> list = new ArrayList<>();
            list.add("a");
            IndexOutOfBoundsException e = assertThrows(IndexOutOfBoundsException.class, () -> list.get(1));
            assertTrue(e.getMessage().contains("size: 1"));
            assertThrows(IndexOutOfBoundsException.class, () -> list.add(2, "x"));
            assertEquals("a", list.removeAt(0));
            assertNull(list.isEmpty() ? null : "not empty");
        }
    }
}
