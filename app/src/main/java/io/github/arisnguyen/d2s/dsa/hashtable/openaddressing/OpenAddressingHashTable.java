package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity.CapacityPolicy;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing.ProbingStrategy;
import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * Hash table storing entries directly in two parallel arrays and resolving collisions by probing for another
 * slot, as dictated by a {@link ProbingStrategy}; valid capacities come from a {@link CapacityPolicy}.
 * <p>
 * Problem it solves: a compact, allocation-free (per entry) dictionary with good cache behaviour, at the price of
 * needing a load factor below 1 and careful deletion.
 * <p>
 * Tombstones: removing an entry cannot simply empty its slot, because that would cut the probe sequence of other
 * keys. The slot is marked with a tombstone instead. Lookups probe past tombstones, inserts reuse the first
 * tombstone of the sequence. Tombstones count towards the load ({@code used}) so a table that only churns
 * (insert/remove) is periodically rehashed in place, purging them, rather than slowing down forever.
 * <p>
 * Resizing: when an insert would consume a fresh slot beyond {@code capacity * loadFactor}, the table is rebuilt.
 * It grows (policy decides the new size) when at least half of the threshold holds live entries, otherwise it is
 * rebuilt at the same capacity just to drop tombstones. Amortised O(1) per insert.
 * <p>
 * Complexity: {@code insert/get/has/remove} expected O(1), worst O(capacity); rebuild O(capacity).
 * Build instances with {@link OpenAddressingHashTableFactory}.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class OpenAddressingHashTable<K, V> implements HashTableADT<K, V> {
    private static final int DEFAULT_CAPACITY = 7;
    private static final float DEFAULT_LOAD_FACTOR = 0.5f;
    private static final int MIN_CAPACITY = 2;
    private static final int NO_SLOT = Integer.MIN_VALUE;

    /** Marks a slot whose entry was removed; unique so it can never equal a user key. */
    private static final Object TOMBSTONE = new Object();

    private final ProbingStrategy<K> probe;
    private final CapacityPolicy capacityPolicy;
    private final float loadFactor;

    private int capacity;
    private int size;
    private int used;
    private int threshold;
    private int modCount;

    private Object[] keys;
    private Object[] values;

    private OpenAddressingHashTable(int capacity, float loadFactor, ProbingStrategy<K> probe,
            CapacityPolicy capacityPolicy) {
        this.probe = probe;
        this.capacityPolicy = capacityPolicy;
        this.loadFactor = loadFactor;
        allocate(capacity);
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
        return (int) ((hashedKey & 0xFFFFFFFFL) % this.capacity);
    }

    @Override
    public void clear() {
        for (int i = 0; i < this.capacity; i++) {
            this.keys[i] = null;
            this.values[i] = null;
        }
        this.size = this.used = 0;
        this.modCount++;
    }

    @Override
    public boolean has(K key) {
        return find(key) >= 0;
    }

    @Override
    public V insert(K key, V value) {
        int slot = find(key);
        if (slot >= 0) {
            V oldValue = valueAt(slot);
            this.values[slot] = value;
            return oldValue;
        }

        // A fresh (never used) slot raises the load; a recycled tombstone does not.
        if (slot == NO_SLOT || (this.keys[~slot] == null && this.used + 1 > this.threshold)) {
            rebuild(slot == NO_SLOT || this.size + 1 > this.threshold / 2);
            slot = find(key);
            if (slot == NO_SLOT)
                throw new IllegalStateException("No free slot found for key after rebuilding the table");
        }

        int index = ~slot;
        if (this.keys[index] == null)
            this.used++;
        this.keys[index] = key;
        this.values[index] = value;
        this.size++;
        this.modCount++;
        return null;
    }

    @Override
    public V get(K key) {
        int slot = find(key);
        return slot >= 0 ? valueAt(slot) : null;
    }

    @Override
    public V remove(K key) {
        int slot = find(key);
        if (slot < 0)
            return null;

        V oldValue = valueAt(slot);
        this.keys[slot] = TOMBSTONE;
        this.values[slot] = null;
        this.size--;
        this.modCount++;
        return oldValue;
    }

    @Override
    public ArrayList<K> keys() {
        ArrayList<K> result = new ArrayList<>(Math.max(this.size, 1));
        for (int i = 0; i < this.capacity; i++) {
            if (isLive(i))
                result.add(keyAt(i));
        }
        return result;
    }

    @Override
    public ArrayList<V> values() {
        ArrayList<V> result = new ArrayList<>(Math.max(this.size, 1));
        for (int i = 0; i < this.capacity; i++) {
            if (isLive(i))
                result.add(valueAt(i));
        }
        return result;
    }

    @Override
    public Iterator<K> iterator() {
        return new Iterator<>() {
            private final int expectedModCount = OpenAddressingHashTable.this.modCount;
            private int nextIndex = advance(0);

            @Override
            public boolean hasNext() {
                checkForComodification();
                return this.nextIndex < OpenAddressingHashTable.this.capacity;
            }

            @Override
            public K next() {
                if (!hasNext())
                    throw new NoSuchElementException("No more keys");
                K key = keyAt(this.nextIndex);
                this.nextIndex = advance(this.nextIndex + 1);
                return key;
            }

            private int advance(int from) {
                int i = from;
                while (i < OpenAddressingHashTable.this.capacity && !isLive(i))
                    i++;
                return i;
            }

            private void checkForComodification() {
                if (this.expectedModCount != OpenAddressingHashTable.this.modCount)
                    throw new ConcurrentModificationException("Table is modified during iteration!");
            }
        };
    }

    /**
     * Walks the probe sequence of the key.
     *
     * @return the slot holding the key (>= 0); otherwise {@code ~index} of the slot where it should be inserted
     *         (first tombstone seen, else the empty slot that ended the search); or {@link #NO_SLOT} when the
     *         whole sequence was visited without finding the key, a tombstone or an empty slot
     */
    private int find(K key) {
        Objects.requireNonNull(key, "key must not be null");
        int home = hashCodeToIndex(key.hashCode());
        int firstTombstone = -1;

        for (int attempt = 0; attempt < this.capacity; attempt++) {
            int index = (int) Math.floorMod(home + this.probe.offset(key, attempt, this.capacity),
                    (long) this.capacity);
            Object slot = this.keys[index];

            if (slot == null)
                return ~(firstTombstone >= 0 ? firstTombstone : index);
            if (slot == TOMBSTONE) {
                if (firstTombstone < 0)
                    firstTombstone = index;
            } else if (slot.equals(key)) {
                return index;
            }
        }
        return firstTombstone >= 0 ? ~firstTombstone : NO_SLOT;
    }

    private void rebuild(boolean grow) {
        Object[] oldKeys = this.keys;
        Object[] oldValues = this.values;
        int oldCapacity = this.capacity;

        allocate(grow ? this.capacityPolicy.adjustCapacity(oldCapacity) : oldCapacity);

        for (int i = 0; i < oldCapacity; i++) {
            Object key = oldKeys[i];
            if (key == null || key == TOMBSTONE)
                continue;

            @SuppressWarnings("unchecked")
            int slot = find((K) key);
            if (slot >= 0 || slot == NO_SLOT)
                throw new IllegalStateException("Probing strategy could not place a key during rehash");

            int index = ~slot;
            this.keys[index] = key;
            this.values[index] = oldValues[i];
            this.used++;
            this.size++;
        }
        this.modCount++;
    }

    private void allocate(int newCapacity) {
        this.capacity = newCapacity;
        this.threshold = Math.max(1, Math.min((int) (newCapacity * (double) this.loadFactor), newCapacity - 1));
        this.keys = new Object[newCapacity];
        this.values = new Object[newCapacity];
        this.size = this.used = 0;
    }

    private boolean isLive(int index) {
        return this.keys[index] != null && this.keys[index] != TOMBSTONE;
    }

    @SuppressWarnings("unchecked")
    private K keyAt(int index) {
        return (K) this.keys[index];
    }

    @SuppressWarnings("unchecked")
    private V valueAt(int index) {
        return (V) this.values[index];
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (int i = 0; i < this.capacity; i++) {
            if (!isLive(i))
                continue;
            if (!first)
                sb.append(", ");
            sb.append(String.format("key=%s,value=%s", this.keys[i], this.values[i]));
            first = false;
        }
        return sb.append("]").toString();
    }

    /**
     * Fluent builder for {@link OpenAddressingHashTable}.
     *
     * @param <K> key type
     * @param <V> value type
     */
    public static final class Builder<K, V> {
        private final ProbingStrategy<K> probe;
        private final CapacityPolicy capacityPolicy;

        private int capacity = DEFAULT_CAPACITY;
        private float loadFactor = DEFAULT_LOAD_FACTOR;

        public Builder(ProbingStrategy<K> probe, CapacityPolicy capacityPolicy) {
            this.probe = Objects.requireNonNull(probe, "probing strategy must not be null");
            this.capacityPolicy = Objects.requireNonNull(capacityPolicy, "capacity policy must not be null");
        }

        /** Initial capacity; rounded up to the nearest size valid for the capacity policy. */
        public Builder<K, V> capacity(int capacity) {
            if (capacity <= 0)
                throw new IllegalArgumentException("Capacity must be greater than 0");

            this.capacity = capacity;
            return this;
        }

        /** Maximum fraction of slots (live entries plus tombstones) in use before a rebuild, in (0, 1]. */
        public Builder<K, V> loadFactor(float loadFactor) {
            if (!(loadFactor > 0) || loadFactor > 1)
                throw new IllegalArgumentException("Load factor must be in (0, 1] but was " + loadFactor);

            this.loadFactor = loadFactor;
            return this;
        }

        public OpenAddressingHashTable<K, V> build() {
            int initial = this.capacityPolicy.initialCapacity(Math.max(this.capacity, MIN_CAPACITY));
            return new OpenAddressingHashTable<>(initial, this.loadFactor, this.probe, this.capacityPolicy);
        }
    }
}
