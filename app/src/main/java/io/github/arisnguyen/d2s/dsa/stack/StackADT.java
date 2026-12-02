package io.github.arisnguyen.d2s.dsa.stack;

/**
 * Last-in, first-out collection (the "Stack" abstract data type).
 *
 * <p>
 * Reading or removing from an empty stack raises
 * {@link java.util.NoSuchElementException}. Iteration is fail-fast and goes
 * from the bottom (oldest) to the top (newest) element.
 *
 * @param <T> element type
 */
public interface StackADT<T> extends Iterable<T> {

    /** Places {@code element} on top. */
    void push(T element);

    /** Removes and returns the top element. */
    T pop();

    /** Returns the top element without removing it. */
    T top();

    /** Number of elements. */
    int size();

    /** {@code true} when the stack holds no element. */
    boolean isEmpty();

    /** Removes every element. */
    void clear();
}
