package io.github.arisnguyen.d2s.dsa.hashtable;

import java.util.Iterator;
import java.util.Objects;
import java.util.function.BinaryOperator;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * Abstract data type of a key/value dictionary backed by a hash table.
 * <p>
 * Problem it solves: look up, store and delete values by an arbitrary key in expected O(1) instead of the O(n)
 * of a list or O(log n) of a search tree, at the cost of losing key ordering.
 * <p>
 * Contract: keys must not be {@code null} ({@link NullPointerException}), must implement consistent
 * {@code equals}/{@code hashCode} and must not be mutated while stored. Values may be {@code null}, so use
 * {@link #has(Object)} to tell "absent" from "mapped to null". Iterators are fail-fast: structural
 * modification during iteration throws {@link java.util.ConcurrentModificationException}. Implementations are
 * not thread-safe.
 * <p>
 * Complexity (n entries, expected / worst): {@code insert}, {@code get}, {@code has}, {@code remove} O(1) /
 * O(n); {@code merge} like {@code insert}; {@code keys}, {@code values}, iteration O(capacity + n);
 * {@code clear} O(capacity).
 *
 * @param <K> key type
 * @param <V> value type
 */
public interface HashTableADT<K, V> extends Iterable<K> {
    /** Number of entries. O(1). */
    int size();

    /** True when there are no entries. O(1). */
    boolean isEmpty();

    /** Maps an arbitrary hash code onto a valid bucket index of the current capacity. O(1). */
    int hashCodeToIndex(int hashedKey);

    /** Removes every entry. */
    void clear();

    /** True when the key is present (even if mapped to {@code null}). */
    boolean has(K key);

    /**
     * Associates the value with the key.
     *
     * @return the previous value, or {@code null} if the key was absent
     */
    V insert(K key, V value);

    /** @return the value mapped to the key, or {@code null} when absent */
    V get(K key);

    /** @return the value mapped to the key, or {@code fallback} when the key is absent */
    default V getOrDefault(K key, V fallback) {
        return has(key) ? get(key) : fallback;
    }

    /**
     * Removes the key.
     *
     * @return the removed value, or {@code null} if the key was absent
     */
    V remove(K key);

    /**
     * Combines {@code value} with the existing value using {@code merger}, or stores {@code value} when the key
     * is absent. Typical use: counters ({@code merge(word, 1, Integer::sum)}).
     *
     * @return the value now associated with the key
     */
    default V merge(K key, V value, BinaryOperator<V> merger) {
        Objects.requireNonNull(merger, "merger must not be null");
        V merged = has(key) ? merger.apply(get(key), value) : value;
        insert(key, merged);
        return merged;
    }

    /** Snapshot of all keys in iteration order. */
    ArrayList<K> keys();

    /** Snapshot of all values in iteration order (same order as {@link #keys()}). */
    ArrayList<V> values();

    /** Fail-fast iterator over the keys. */
    @Override
    Iterator<K> iterator();
}
