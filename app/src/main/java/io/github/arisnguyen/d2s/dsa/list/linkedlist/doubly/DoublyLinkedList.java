package io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.LinkedListADT;

/**
 * Doubly linked list with head and tail pointers.
 *
 * <p>
 * <b>Problem it solves:</b> a sequence that must be walked in both directions
 * and edited at both ends or at a known position (browser back/forward
 * history, an editor's cursor, an LRU chain). Every node knows its predecessor
 * and successor, so removing a node you already hold needs no search, and
 * indexed access walks from whichever end is closer.
 *
 * <p>
 * <b>Complexity</b> (n = size):
 * <ul>
 * <li>{@code addFirst}, {@code addLast}, {@code removeFirst},
 * {@code removeLast}, {@code size}, {@code isEmpty}: O(1)</li>
 * <li>{@code get}, {@code set}, {@code add(index, e)}, {@code removeAt}: O(min(i, n-i))
 * - still O(n) worst case, but never more than n/2 hops</li>
 * <li>{@code indexOf}, {@code contains}, {@code remove(Object)}: O(n)</li>
 * <li>{@code clear}: O(n)</li>
 * <li>{@link Cursor} moves: O(1); {@link Cursor#truncateAfter()}: O(k) for k
 * removed nodes</li>
 * </ul>
 *
 * <p>
 * Not thread-safe. Iterators and cursors are fail-fast.
 *
 * @param <T> element type
 */
public final class DoublyLinkedList<T> implements LinkedListADT<T> {

    private static final class Node<T> {
        private T data;
        private Node<T> prev;
        private Node<T> next;

        private Node(T data, Node<T> prev, Node<T> next) {
            this.data = data;
            this.prev = prev;
            this.next = next;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;
    private int modCount;

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public void clear() {
        Node<T> current = head;
        while (current != null) {
            Node<T> next = current.next;
            current.prev = null;
            current.next = null;
            current.data = null;
            current = next;
        }
        head = null;
        tail = null;
        size = 0;
        modCount++;
    }

    @Override
    public void addFirst(T data) {
        Node<T> node = new Node<>(data, null, head);
        if (head == null) {
            tail = node;
        } else {
            head.prev = node;
        }
        head = node;
        size++;
        modCount++;
    }

    @Override
    public void addLast(T data) {
        Node<T> node = new Node<>(data, tail, null);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
        modCount++;
    }

    @Override
    public void add(int index, T data) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
        if (index == size) {
            addLast(data);
            return;
        }
        Node<T> successor = nodeAt(index);
        linkBefore(successor, data);
    }

    @Override
    public T get(int index) {
        checkElementIndex(index);
        return nodeAt(index).data;
    }

    @Override
    public void set(int index, T data) {
        checkElementIndex(index);
        nodeAt(index).data = data;
    }

    @Override
    public T removeFirst() {
        if (isEmpty()) {
            throw new NoSuchElementException("List is empty");
        }
        return unlink(head);
    }

    @Override
    public T removeLast() {
        if (isEmpty()) {
            throw new NoSuchElementException("List is empty");
        }
        return unlink(tail);
    }

    @Override
    public boolean remove(Object object) {
        for (Node<T> current = head; current != null; current = current.next) {
            if (Objects.equals(object, current.data)) {
                unlink(current);
                return true;
            }
        }
        return false;
    }

    @Override
    public T removeAt(int index) {
        checkElementIndex(index);
        return unlink(nodeAt(index));
    }

    @Override
    public int indexOf(Object object) {
        int index = 0;
        for (Node<T> current = head; current != null; current = current.next, index++) {
            if (Objects.equals(object, current.data)) {
                return index;
            }
        }
        return -1;
    }

    @Override
    public boolean contains(Object object) {
        return indexOf(object) >= 0;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> current = head;
            private final int expectedModCount = modCount;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public T next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException("List modified during iteration");
                }
                if (current == null) {
                    throw new NoSuchElementException("No more elements");
                }
                T data = current.data;
                current = current.next;
                return data;
            }
        };
    }

    /**
     * Opens a bidirectional cursor positioned on the first element.
     *
     * @throws IllegalStateException if the list is empty
     */
    public Cursor cursorAtFirst() {
        requireNonEmptyForCursor();
        return new Cursor(head);
    }

    /**
     * Opens a bidirectional cursor positioned on the last element.
     *
     * @throws IllegalStateException if the list is empty
     */
    public Cursor cursorAtLast() {
        requireNonEmptyForCursor();
        return new Cursor(tail);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (Node<T> current = head; current != null; current = current.next) {
            sb.append(current.data);
            if (current.next != null) {
                sb.append(", ");
            }
        }
        return sb.append(']').toString();
    }

    /**
     * A movable position on the list, always standing on an element. It lets
     * callers step to the neighbouring element in O(1) instead of paying an
     * indexed lookup per step. Edits made through the cursor keep it valid;
     * any other structural modification of the list invalidates it and the
     * next call throws {@link ConcurrentModificationException}.
     */
    public final class Cursor {
        private Node<T> current;
        private int expectedModCount = modCount;

        private Cursor(Node<T> start) {
            this.current = start;
        }

        /** Element under the cursor. */
        public T current() {
            checkForComodification();
            return current.data;
        }

        public boolean hasPrevious() {
            checkForComodification();
            return current.prev != null;
        }

        public boolean hasNext() {
            checkForComodification();
            return current.next != null;
        }

        /**
         * Moves one element towards the head.
         *
         * @return the new current element
         * @throws NoSuchElementException if already on the first element
         */
        public T moveToPrevious() {
            if (!hasPrevious()) {
                throw new NoSuchElementException("Already at the first element");
            }
            current = current.prev;
            return current.data;
        }

        /**
         * Moves one element towards the tail.
         *
         * @return the new current element
         * @throws NoSuchElementException if already on the last element
         */
        public T moveToNext() {
            if (!hasNext()) {
                throw new NoSuchElementException("Already at the last element");
            }
            current = current.next;
            return current.data;
        }

        /** Inserts {@code data} right after the current element and moves onto it. O(1). */
        public void insertAfterAndMove(T data) {
            checkForComodification();
            Node<T> node = new Node<>(data, current, current.next);
            if (current.next == null) {
                tail = node;
            } else {
                current.next.prev = node;
            }
            current.next = node;
            size++;
            modCount++;
            expectedModCount = modCount;
            current = node;
        }

        /**
         * Removes every element after the current one.
         *
         * @return how many elements were removed; O(k)
         */
        public int truncateAfter() {
            checkForComodification();
            int removed = 0;
            Node<T> node = current.next;
            while (node != null) {
                Node<T> next = node.next;
                node.prev = null;
                node.next = null;
                node.data = null;
                node = next;
                removed++;
            }
            current.next = null;
            tail = current;
            size -= removed;
            if (removed > 0) {
                modCount++;
            }
            expectedModCount = modCount;
            return removed;
        }

        private void checkForComodification() {
            if (modCount != expectedModCount) {
                throw new ConcurrentModificationException("List modified while cursor was open");
            }
        }
    }

    private void requireNonEmptyForCursor() {
        if (isEmpty()) {
            throw new IllegalStateException("Cannot open a cursor on an empty list");
        }
    }

    private void linkBefore(Node<T> successor, T data) {
        Node<T> predecessor = successor.prev;
        Node<T> node = new Node<>(data, predecessor, successor);
        successor.prev = node;
        if (predecessor == null) {
            head = node;
        } else {
            predecessor.next = node;
        }
        size++;
        modCount++;
    }

    private T unlink(Node<T> node) {
        T data = node.data;
        if (node.prev == null) {
            head = node.next;
        } else {
            node.prev.next = node.next;
        }
        if (node.next == null) {
            tail = node.prev;
        } else {
            node.next.prev = node.prev;
        }
        node.data = null;
        node.prev = null;
        node.next = null;
        size--;
        modCount++;
        return data;
    }

    private Node<T> nodeAt(int index) {
        Node<T> node;
        if (index < size / 2) {
            node = head;
            for (int i = 0; i < index; i++) {
                node = node.next;
            }
        } else {
            node = tail;
            for (int i = size - 1; i > index; i--) {
                node = node.prev;
            }
        }
        return node;
    }

    private void checkElementIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }
}
