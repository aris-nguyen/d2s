package io.github.arisnguyen.d2s.dsa.tree;

import java.util.Iterator;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * Abstract data type of an ordered set of unique elements.
 * <p>
 * Problem it solves: keep elements sorted while supporting insert, delete and lookup, and answer ordered
 * questions a hash table cannot: "smallest/largest", "nearest element below/above x", "everything between a and
 * b", "top N". Elements must be non-null and mutually comparable; nulls raise {@link NullPointerException}.
 * Iterators are fail-fast. Implementations are not thread-safe.
 *
 * @param <T> element type
 */
public interface TreeADT<T extends Comparable<T>> extends Iterable<T> {
    int size();

    boolean isEmpty();

    void clear();

    /** Number of levels (0 for an empty tree). */
    int height();

    boolean contains(T element);

    /** @return true if added, false if an equal element was already present */
    boolean add(T element);

    /** @return true if removed, false if absent */
    boolean remove(T element);

    /** @return the greatest element less than or equal to {@code element} */
    Optional<T> floor(T element);

    /** @return the smallest element greater than or equal to {@code element} */
    Optional<T> ceiling(T element);

    /** @return the greatest element strictly less than {@code element} */
    Optional<T> lower(T element);

    /** @return the smallest element strictly greater than {@code element} */
    Optional<T> higher(T element);

    /**
     * @return all elements {@code e} with {@code from <= e <= to}, ascending
     * @throws IllegalArgumentException if {@code from > to}
     */
    ArrayList<T> range(T from, T to);

    /** @return up to {@code n} largest elements, largest first */
    ArrayList<T> largest(int n);

    Iterator<T> traverse(TreeTraversalOrder order);
}
