package io.github.arisnguyen.d2s.dsa.queue;

import java.util.Iterator;
import java.util.NoSuchElementException;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.LinkedListADT;
import io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.DoublyLinkedList;

/**
 * Unbounded FIFO queue stored in the repository's {@link DoublyLinkedList}:
 * enqueue at the tail, dequeue at the head.
 *
 * <p>
 * <b>Problem it solves:</b> hand work over in arrival order when the amount of
 * waiting work is not known in advance (a backlog that may spike). Because no
 * capacity is fixed, producers are never refused; the trade-off is one node
 * allocation per element and the risk of unbounded memory growth, which is why
 * a bounded {@link CircularArrayQueue} is preferable at a system edge.
 *
 * <p>
 * <b>Complexity</b> (n = size): {@code enQueue}, {@code deQueue},
 * {@code peek}, {@code size}, {@code isEmpty}: O(1); {@code clear}: O(n);
 * iteration O(n) total.
 *
 * <p>
 * Not thread-safe. The iterator is fail-fast (it is the backing list's).
 *
 * @param <T> element type; {@code null} elements are allowed
 */
public final class LinkedListQueue<T> implements QueueADT<T> {

    private final LinkedListADT<T> list = new DoublyLinkedList<>();

    @Override
    public void enQueue(T element) {
        list.addLast(element);
    }

    @Override
    public T deQueue() {
        requireNotEmpty();
        return list.removeFirst();
    }

    @Override
    public T peek() {
        requireNotEmpty();
        return list.get(0);
    }

    @Override
    public int size() {
        return list.size();
    }

    @Override
    public boolean isEmpty() {
        return list.isEmpty();
    }

    @Override
    public void clear() {
        list.clear();
    }

    @Override
    public Iterator<T> iterator() {
        return list.iterator();
    }

    @Override
    public String toString() {
        return list.toString();
    }

    private void requireNotEmpty() {
        if (list.isEmpty()) {
            throw new NoSuchElementException("Queue is empty");
        }
    }
}
