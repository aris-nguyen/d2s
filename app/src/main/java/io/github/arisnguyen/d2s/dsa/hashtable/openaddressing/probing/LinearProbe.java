package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing;

/**
 * Linear probing: {@code offset = attempt * step}. Cache friendly but prone to primary clustering.
 * <p>
 * The whole table is reachable only when {@code gcd(step, capacity) == 1}; pair it with
 * {@link io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity.LinearProbingCapacityPolicy} using the
 * same step. Complexity per probe: O(1).
 *
 * @param <K> key type
 */
public final class LinearProbe<K> implements ProbingStrategy<K> {
    private final int step;

    public LinearProbe(int step) {
        if (step <= 0)
            throw new IllegalArgumentException("Step must be greater than 0 but was " + step);
        this.step = step;
    }

    public int step() {
        return this.step;
    }

    @Override
    public long offset(K key, int attempt, int capacity) {
        return (long) attempt * this.step;
    }
}
