package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing;

/**
 * Double hashing: {@code offset = attempt * step(key)} where the step comes from a second hash of the key, so
 * keys colliding on the home slot still follow different probe sequences (no clustering).
 * <p>
 * The step is forced to be coprime with the capacity, which guarantees the sequence reaches every slot.
 * Complexity per probe: O(1) amortised (computing the step costs O(log capacity) gcd steps).
 *
 * @param <K> key type
 */
public final class DoubleHashingProbingStrategy<K> implements ProbingStrategy<K> {
    @Override
    public long offset(K key, int attempt, int capacity) {
        if (attempt <= 0 || capacity <= 1)
            return Math.max(attempt, 0);
        return (long) attempt * step(key, capacity);
    }

    private static int step(Object key, int capacity) {
        int h = key.hashCode();
        h = (h ^ (h >>> 16)) * 0x45d9f3b;
        int step = 1 + Math.floorMod(h, capacity - 1);
        while (gcd(step, capacity) != 1)
            step++;
        return step;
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
