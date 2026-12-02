package io.github.arisnguyen.d2s.dsa.queue;

/**
 * First-in, first-out collection (the "Queue" abstract data type).
 *
 * <p>
 * Reading or removing from an empty queue raises
 * {@link java.util.NoSuchElementException}. Iteration is fail-fast and goes
 * from the front (next to leave) to the back (last to arrive).
 *
 * @param <T> element type
 */
public interface QueueADT<T> extends Iterable<T> {

    /** Adds {@code element} at the back. */
    void enQueue(T element);

    /** Removes and returns the front element. */
    T deQueue();

    /** Returns the front element without removing it. */
    T peek();

    /** Number of elements. */
    int size();

    /** {@code true} when the queue holds no element. */
    boolean isEmpty();

    /** Removes every element. */
    void clear();
}
