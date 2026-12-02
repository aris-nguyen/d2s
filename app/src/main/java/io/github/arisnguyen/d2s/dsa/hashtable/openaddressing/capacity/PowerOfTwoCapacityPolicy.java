package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity;

/** Capacities that are powers of two, required for quadratic (triangular) probing to visit every slot. */
public final class PowerOfTwoCapacityPolicy implements CapacityPolicy {
    @Override
    public int adjustCapacity(int capacity) {
        return CapacityPolicy.doubled(Integer.highestOneBit(capacity));
    }

    @Override
    public int initialCapacity(int requested) {
        int power = Integer.highestOneBit(requested);
        return power == requested ? requested : CapacityPolicy.doubled(power);
    }
}
