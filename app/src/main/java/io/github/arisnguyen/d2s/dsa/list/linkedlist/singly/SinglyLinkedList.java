package io.github.arisnguyen.d2s.dsa.list.linkedlist.singly;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.LinkedListADT;

/**
 * Singly linked list with head and tail pointers.
 *
 * <p>
 * <b>Problem it solves:</b> a sequence that is consumed from the front and fed
 * at the back (a music play queue, a work backlog) and that has frequent
 * insertions/removals but little random access. Each element costs one node
 * and one forward pointer; no shifting and no resizing ever occurs.
 *
 * <p>
 * <b>Complexity</b> (n = size):
 * <ul>
 * <li>{@code addFirst}, {@code addLast}, {@code removeFirst}, {@code size},
 * {@code isEmpty}: O(1) (the tail pointer makes {@code addLast} constant)</li>
 * <li>{@code removeLast}: O(n) - a singly linked node cannot reach its
 * predecessor, so the list is walked to find it</li>
 * <li>{@code get}, {@code set}, {@code add(index, e)}, {@code removeAt}:
 * O(n)</li>
 * <li>{@code indexOf}, {@code contains}, {@code remove(Object)}: O(n)</li>
 * <li>{@code clear}: O(n) (unlinks nodes so they are collectable)</li>
 * </ul>
 *
 * <p>
 * Not thread-safe. Iterators are fail-fast.
 *
 * @param <T> element type
 */
public final class SinglyLinkedList<T> implements LinkedListADT<T> {

    private static final class Node<T> {
        private T data;
        private Node<T> next;

        private Node(T data, Node<T> next) {
            this.data = data;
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
            current.data = null;
            current.next = null;
            current = next;
        }
        head = null;
        tail = null;
        size = 0;
        modCount++;
    }

    @Override
    public void addFirst(T data) {
        head = new Node<>(data, head);
        if (tail == null) {
            tail = head;
        }
        size++;
        modCount++;
    }

    @Override
    public void addLast(T data) {
        Node<T> node = new Node<>(data, null);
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
        if (index == 0) {
            addFirst(data);
        } else if (index == size) {
            addLast(data);
        } else {
            Node<T> prev = nodeAt(index - 1);
            prev.next = new Node<>(data, prev.next);
            size++;
            modCount++;
        }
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
        Node<T> oldHead = head;
        T data = oldHead.data;
        head = oldHead.next;
        if (head == null) {
            tail = null;
        }
        oldHead.data = null;
        oldHead.next = null;
        size--;
        modCount++;
        return data;
    }

    @Override
    public T removeLast() {
        if (isEmpty()) {
            throw new NoSuchElementException("List is empty");
        }
        return unlinkAfter(size == 1 ? null : nodeAt(size - 2));
    }

    @Override
    public boolean remove(Object object) {
        Node<T> prev = null;
        for (Node<T> current = head; current != null; prev = current, current = current.next) {
            if (Objects.equals(object, current.data)) {
                unlinkAfter(prev);
                return true;
            }
        }
        return false;
    }

    @Override
    public T removeAt(int index) {
        checkElementIndex(index);
        return unlinkAfter(index == 0 ? null : nodeAt(index - 1));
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

    /** Unlinks the node following {@code prev} ({@code null} means the head). */
    private T unlinkAfter(Node<T> prev) {
        if (prev == null) {
            return removeFirst();
        }
        Node<T> victim = prev.next;
        T data = victim.data;
        prev.next = victim.next;
        if (victim == tail) {
            tail = prev;
        }
        victim.data = null;
        victim.next = null;
        size--;
        modCount++;
        return data;
    }

    private Node<T> nodeAt(int index) {
        Node<T> current = head;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current;
    }

    private void checkElementIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }
}
