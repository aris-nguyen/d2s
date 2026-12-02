package io.github.arisnguyen.d2s.dsa.list.linkedlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.DoublyLinkedList;
import io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.SinglyLinkedList;

@DisplayName("Linked list shared behaviour")
class LinkedListBehaviourTest {

    private static void failFastScenario(Supplier<LinkedListADT<Integer>> factory) {
        LinkedListADT<Integer> list = factory.get();
        list.addLast(1);
        list.addLast(2);
        Iterator<Integer> it = list.iterator();
        it.next();
        list.removeFirst();
        assertThrows(ConcurrentModificationException.class, it::next);
    }

    private static void midInsertAndRemoveScenario(Supplier<LinkedListADT<Integer>> factory) {
        LinkedListADT<Integer> list = factory.get();
        for (int i = 0; i < 7; i++) {
            list.addLast(i);
        }
        list.add(5, 99);
        assertEquals("[0, 1, 2, 3, 4, 99, 5, 6]", list.toString());
        assertEquals(99, list.removeAt(5));
        assertEquals(6, list.removeLast());
        assertEquals(5, list.get(5));
        assertEquals(4, list.get(4));
    }

    @Nested
    @DisplayName("SinglyLinkedList")
    class Singly {
        @Test
        @DisplayName("iterator is fail-fast")
        void failFast() {
            failFastScenario(SinglyLinkedList::new);
        }

        @Test
        @DisplayName("middle insert/remove keep tail correct")
        void mid() {
            midInsertAndRemoveScenario(SinglyLinkedList::new);
        }

        @Test
        @DisplayName("removing the tail by value keeps addLast working")
        void tailRemoval() {
            SinglyLinkedList<Integer> list = new SinglyLinkedList<>();
            list.addLast(1);
            list.addLast(2);
            list.remove(2);
            list.addLast(3);
            assertEquals("[1, 3]", list.toString());
        }
    }

    @Nested
    @DisplayName("DoublyLinkedList")
    class Doubly {
        @Test
        @DisplayName("iterator is fail-fast")
        void failFast() {
            failFastScenario(DoublyLinkedList::new);
        }

        @Test
        @DisplayName("middle insert/remove work from both halves")
        void mid() {
            midInsertAndRemoveScenario(DoublyLinkedList::new);
        }
    }
}
