package io.github.arisnguyen.d2s.dsa.queue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Bounded FIFO queue over a fixed array treated as a ring: the head index
 * chases the tail index around the array so that neither enqueue nor dequeue
 * ever shifts elements.
 *
 * <p>
 * <b>Problem it solves:</b> a hand-off buffer with a hard memory ceiling and
 * back-pressure (print spooler, request intake, producer/consumer buffer).
 * When full, {@link #offer(Object)} reports it and {@link #enQueue(Object)}
 * fails loudly instead of growing without limit. Storage is allocated once, so
 * there are no per-element nodes and no GC churn.
 *
 * <p>
 * <b>Complexity</b> (n = size): {@code enQueue}, {@code offer}, {@code deQueue},
 * {@code peek}, {@code size}, {@code isEmpty}, {@code isFull}: O(1) worst case
 * (no amortization, no resizing); {@code clear}: O(n); iteration O(n) total.
 *
 * <p>
 * Not thread-safe. The iterator is fail-fast.
 *
 * @param <T> element type; {@code null} elements are allowed
 */
public final class CircularArrayQueue<T> implements QueueADT<T> {

    private final Object[] ring;
    private int head;
    private int size;
    private int modCount;

    /**
     * @param capacity maximum number of elements, at least 1
     * @throws IllegalArgumentException if {@code capacity} is less than 1
     */
    public CircularArrayQueue(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be at least 1: " + capacity);
        }
        this.ring = new Object[capacity];
    }

    /**
     * Adds an element at the back.
     *
     * @throws IllegalStateException if the queue is full
     */
    @Override
    public void enQueue(T element) {
        if (!offer(element)) {
            throw new IllegalStateException("Queue is full (capacity " + ring.length + ")");
        }
    }

    /**
     * Adds an element at the back unless the queue is full.
     *
     * @return {@code true} if added, {@code false} if the queue is full
     */
    public boolean offer(T element) {
        if (isFull()) {
            return false;
        }
        ring[(head + size) % ring.length] = element;
        size++;
        modCount++;
        return true;
    }

    @Override
    public T deQueue() {
        requireNotEmpty();
        T element = elementAt(head);
        ring[head] = null;
        head = (head + 1) % ring.length;
        size--;
        modCount++;
        return element;
    }

    @Override
    public T peek() {
        requireNotEmpty();
        return elementAt(head);
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    /** {@code true} when {@link #size()} equals {@link #capacity()}. */
    public boolean isFull() {
        return size == ring.length;
    }

    /** Fixed maximum number of elements. */
    public int capacity() {
        return ring.length;
    }

    /** Free slots left. */
    public int remainingCapacity() {
        return ring.length - size;
    }

    @Override
    public void clear() {
        for (int i = 0; i < size; i++) {
            ring[(head + i) % ring.length] = null;
        }
        head = 0;
        size = 0;
        modCount++;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private int visited;
            private final int expectedModCount = modCount;

            @Override
            public boolean hasNext() {
                return visited < size;
            }

            @Override
            public T next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException("Queue modified during iteration");
                }
                if (!hasNext()) {
                    throw new NoSuchElementException("No more elements");
                }
                return elementAt((head + visited++) % ring.length);
            }
        };
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(ring[(head + i) % ring.length]);
        }
        return sb.append(']').toString();
    }

    @SuppressWarnings("unchecked")
    private T elementAt(int physicalIndex) {
        return (T) ring[physicalIndex];
    }

    private void requireNotEmpty() {
        if (size == 0) {
            throw new NoSuchElementException("Queue is empty");
        }
    }
}
