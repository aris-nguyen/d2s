package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity;

/**
 * Decides valid table capacities for a probing strategy (for example prime or power-of-two sizes) so the probe
 * sequence can reach every slot.
 */
public interface CapacityPolicy {
    /** Largest capacity a policy will ever produce. */
    int MAX_CAPACITY = 1 << 30;

    /**
     * @return a valid capacity strictly larger than (at least double) {@code capacity}
     * @throws IllegalStateException when the table cannot grow any further
     */
    int adjustCapacity(int capacity);

    /** @return the smallest valid capacity that is at least {@code requested} */
    default int initialCapacity(int requested) {
        return requested;
    }

    /** Guards the doubling used by the policies. */
    static int doubled(int capacity) {
        if (capacity > MAX_CAPACITY / 2)
            throw new IllegalStateException("Hash table cannot grow beyond " + MAX_CAPACITY + " slots");
        return capacity * 2;
    }
}
