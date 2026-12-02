package io.github.arisnguyen.d2s.dsa.hashtable.separatechaining;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.Node;
import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;
import io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.DoublyLinkedList;

/**
 * Hash table resolving collisions by chaining: every bucket owns a linked list of the entries hashing to it.
 * <p>
 * Problem it solves: constant-time dictionary whose performance degrades gracefully (no clustering, no
 * tombstones) when the load factor is exceeded, and which tolerates load factors above 1.
 * <p>
 * Resizing: when {@code size > capacity * loadFactor} the capacity doubles and every entry is redistributed
 * (amortised O(1) per insert). Removal never shrinks the table.
 * <p>
 * Complexity: {@code insert/get/has/remove} expected O(1 + load factor), worst O(n) when all keys collide;
 * resize O(n); iteration O(capacity + n).
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class SeparateChainingHashTable<K, V> implements HashTableADT<K, V> {
    private static final int DEFAULT_CAPACITY = 10;
    private static final float DEFAULT_LOAD_FACTOR = 0.5f;
    private static final int MAX_CAPACITY = 1 << 30;

    private final float loadFactor;

    private int capacity;
    private int size;
    private int threshold;
    private int modCount;

    private DoublyLinkedList<Node<K, V>>[] table;

    public SeparateChainingHashTable() {
        this(DEFAULT_CAPACITY, DEFAULT_LOAD_FACTOR);
    }

    public SeparateChainingHashTable(int capacity) {
        this(capacity, DEFAULT_LOAD_FACTOR);
    }

    /**
     * @param capacity   initial number of buckets, must be positive
     * @param loadFactor average chain length that triggers growth, must be positive and finite
     */
    public SeparateChainingHashTable(int capacity, float loadFactor) {
        if (capacity <= 0)
            throw new IllegalArgumentException("Capacity must be greater than 0 but was " + capacity);
        if (!(loadFactor > 0) || Float.isInfinite(loadFactor))
            throw new IllegalArgumentException("Load factor must be positive and finite but was " + loadFactor);

        this.capacity = capacity;
        this.loadFactor = loadFactor;
        this.threshold = computeThreshold(capacity, loadFactor);
        this.table = newTable(capacity);
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public boolean isEmpty() {
        return this.size == 0;
    }

    @Override
    public int hashCodeToIndex(int hashedKey) {
        return indexFor(hashedKey, this.capacity);
    }

    @Override
    public void clear() {
        for (int i = 0; i < this.table.length; i++) {
            this.table[i] = null;
        }
        this.size = 0;
        this.modCount++;
    }

    @Override
    public boolean has(K key) {
        return findNode(key) != null;
    }

    @Override
    public V insert(K key, V value) {
        Node<K, V> existing = findNode(key);
        if (existing != null) {
            V oldValue = existing.getValue();
            existing.setValue(value);
            return oldValue;
        }

        Node<K, V> node = new Node<>(key, value);
        bucketFor(node.getHash()).addLast(node);
        this.modCount++;
        if (++this.size > this.threshold)
            this.resizeTable();
        return null;
    }

    @Override
    public V get(K key) {
        Node<K, V> node = findNode(key);
        return node == null ? null : node.getValue();
    }

    @Override
    public V remove(K key) {
        Node<K, V> node = findNode(key);
        if (node == null)
            return null;

        this.table[hashCodeToIndex(node.getHash())].remove(node);
        this.size--;
        this.modCount++;
        return node.getValue();
    }

    @Override
    public ArrayList<K> keys() {
        ArrayList<K> keys = new ArrayList<>(Math.max(this.size, 1));
        for (DoublyLinkedList<Node<K, V>> bucket : this.table) {
            if (bucket == null)
                continue;
            for (Node<K, V> node : bucket)
                keys.add(node.getKey());
        }
        return keys;
    }

    @Override
    public ArrayList<V> values() {
        ArrayList<V> values = new ArrayList<>(Math.max(this.size, 1));
        for (DoublyLinkedList<Node<K, V>> bucket : this.table) {
            if (bucket == null)
                continue;
            for (Node<K, V> node : bucket)
                values.add(node.getValue());
        }
        return values;
    }

    @Override
    public Iterator<K> iterator() {
        return new Iterator<>() {
            private final int expectedModCount = SeparateChainingHashTable.this.modCount;
            private int bucketIndex = -1;
            private Iterator<Node<K, V>> bucketIterator = null;

            @Override
            public boolean hasNext() {
                checkForComodification();
                while (this.bucketIterator == null || !this.bucketIterator.hasNext()) {
                    if (++this.bucketIndex >= SeparateChainingHashTable.this.capacity) {
                        this.bucketIndex = SeparateChainingHashTable.this.capacity;
                        return false;
                    }

                    DoublyLinkedList<Node<K, V>> bucket = SeparateChainingHashTable.this.table[this.bucketIndex];
                    this.bucketIterator = bucket == null ? null : bucket.iterator();
                }
                return true;
            }

            @Override
            public K next() {
                if (!hasNext())
                    throw new NoSuchElementException("No more keys");
                return this.bucketIterator.next().getKey();
            }

            private void checkForComodification() {
                if (this.expectedModCount != SeparateChainingHashTable.this.modCount)
                    throw new ConcurrentModificationException("Table is modified during iteration!");
            }
        };
    }

    private Node<K, V> findNode(K key) {
        Objects.requireNonNull(key, "key must not be null");
        DoublyLinkedList<Node<K, V>> bucket = this.table[hashCodeToIndex(key.hashCode())];
        if (bucket == null)
            return null;

        for (Node<K, V> node : bucket) {
            if (node.getKey().equals(key))
                return node;
        }
        return null;
    }

    private DoublyLinkedList<Node<K, V>> bucketFor(int hash) {
        int index = hashCodeToIndex(hash);
        if (this.table[index] == null)
            this.table[index] = new DoublyLinkedList<>();
        return this.table[index];
    }

    private void resizeTable() {
        if (this.capacity >= MAX_CAPACITY) {
            this.threshold = Integer.MAX_VALUE;
            return;
        }

        int newCapacity = this.capacity << 1;
        DoublyLinkedList<Node<K, V>>[] newTable = newTable(newCapacity);

        for (DoublyLinkedList<Node<K, V>> bucket : this.table) {
            if (bucket == null)
                continue;

            for (Node<K, V> node : bucket) {
                int index = indexFor(node.getHash(), newCapacity);
                if (newTable[index] == null)
                    newTable[index] = new DoublyLinkedList<>();
                newTable[index].addLast(node);
            }
        }

        this.table = newTable;
        this.capacity = newCapacity;
        this.threshold = computeThreshold(newCapacity, this.loadFactor);
        this.modCount++;
    }

    private static int computeThreshold(int capacity, float loadFactor) {
        return (int) Math.min(Integer.MAX_VALUE, (long) (capacity * (double) loadFactor));
    }

    private static int indexFor(int hash, int capacity) {
        return (int) ((hash & 0xFFFFFFFFL) % capacity);
    }

    @SuppressWarnings("unchecked")
    private static <K, V> DoublyLinkedList<Node<K, V>>[] newTable(int capacity) {
        return (DoublyLinkedList<Node<K, V>>[]) new DoublyLinkedList[capacity];
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (DoublyLinkedList<Node<K, V>> bucket : this.table) {
            if (bucket == null)
                continue;
            for (Node<K, V> node : bucket) {
                if (!first)
                    sb.append(", ");
                sb.append(node);
                first = false;
            }
        }
        return sb.append("]").toString();
    }
}
