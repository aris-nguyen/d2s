package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity;

/** Prime capacities, so any non-zero double-hashing step is coprime with the table size. */
public final class PrimeCapacityPolicy implements CapacityPolicy {
    @Override
    public int adjustCapacity(int capacity) {
        return initialCapacity(CapacityPolicy.doubled(capacity));
    }

    @Override
    public int initialCapacity(int requested) {
        int candidate = Math.max(requested, 2);
        while (!isPrime(candidate))
            candidate++;
        return candidate;
    }

    private static boolean isPrime(int n) {
        if (n < 2)
            return false;
        if (n % 2 == 0)
            return n == 2;
        for (long i = 3; i * i <= n; i += 2) {
            if (n % i == 0)
                return false;
        }
        return true;
    }
}
