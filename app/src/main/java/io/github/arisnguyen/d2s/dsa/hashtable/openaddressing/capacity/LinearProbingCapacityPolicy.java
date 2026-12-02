package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity;

/**
 * Keeps the capacity coprime with the linear probing step so the probe sequence covers the whole table.
 * Growth at least doubles the capacity, giving amortised O(1) inserts.
 */
public final class LinearProbingCapacityPolicy implements CapacityPolicy {
    private final int step;

    public LinearProbingCapacityPolicy(int step) {
        if (step <= 0)
            throw new IllegalArgumentException("Step must be greater than 0 but was " + step);
        this.step = step;
    }

    @Override
    public int adjustCapacity(int capacity) {
        return initialCapacity(CapacityPolicy.doubled(capacity));
    }

    @Override
    public int initialCapacity(int requested) {
        int capacity = requested;
        while (gcd(capacity, this.step) != 1)
            capacity++;
        return capacity;
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return a;
    }
}
