package io.github.arisnguyen.d2s.dsa.hashtable;

import java.util.Objects;

/**
 * A key/value entry stored inside a bucket chain.
 * <p>
 * The key and its cached hash are immutable; only the value can be replaced, which lets a table update an entry
 * in place without re-hashing. Equality is identity based on purpose so a chain can remove exactly this entry.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class Node<K, V> {
    private final int hash;
    private final K key;
    private V value;

    public Node(K key, V value) {
        this.key = Objects.requireNonNull(key, "key must not be null");
        this.hash = key.hashCode();
        this.value = value;
    }

    public int getHash() {
        return hash;
    }

    public K getKey() {
        return key;
    }

    public V getValue() {
        return value;
    }

    public void setValue(V value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return String.format("key=%s,value=%s", this.key, this.value);
    }
}
