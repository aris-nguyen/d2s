package io.github.arisnguyen.d2s.dsa.list;

/**
 * Ordered, index-addressable sequence of elements (the "List" abstract data type).
 *
 * <p>
 * Contract shared by every list in this repository:
 * <ul>
 * <li>{@code null} elements are permitted; {@link #indexOf(Object)} and
 * {@link #remove(Object)} compare with {@code Objects.equals}.</li>
 * <li>Index arguments outside the valid range raise
 * {@link IndexOutOfBoundsException}; removing from an empty list with
 * {@link #removeFirst()} / {@link #removeLast()} raises
 * {@link java.util.NoSuchElementException}.</li>
 * <li>Iterators are fail-fast: a structural modification made behind an
 * iterator's back makes the next call raise
 * {@link java.util.ConcurrentModificationException}.</li>
 * </ul>
 *
 * @param <T> element type
 */
public interface ListADT<T> extends Iterable<T> {

    /** Number of elements currently stored. O(1). */
    int size();

    /** {@code true} when the list holds no element. O(1). */
    boolean isEmpty();

    /** Removes every element and releases references for GC. O(n). */
    void clear();

    /** Inserts at index 0, shifting existing elements right. */
    void addFirst(T data);

    /** Appends at the tail. */
    void addLast(T data);

    /** Inserts at {@code index} (0..size inclusive), shifting later elements right. */
    void add(int index, T data);

    /** Returns the element at {@code index} (0..size-1). */
    T get(int index);

    /** Replaces the element at {@code index}; not a structural modification. */
    void set(int index, T data);

    /** Removes and returns the first element. */
    T removeFirst();

    /** Removes and returns the last element. */
    T removeLast();

    /** Removes the first element equal to {@code object}; returns whether one was found. */
    boolean remove(Object object);

    /** Removes and returns the element at {@code index}. */
    T removeAt(int index);

    /** Index of the first element equal to {@code object}, or -1. */
    int indexOf(Object object);

    /** {@code true} when {@link #indexOf(Object)} finds the element. */
    boolean contains(Object object);
}
