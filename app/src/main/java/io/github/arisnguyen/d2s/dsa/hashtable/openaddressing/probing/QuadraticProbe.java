package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing;

/**
 * Triangular-number quadratic probing: {@code offset = (attempt^2 + attempt) / 2}. Avoids primary clustering and
 * visits every slot when the capacity is a power of two (see
 * {@link io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity.PowerOfTwoCapacityPolicy}).
 * Complexity per probe: O(1).
 *
 * @param <K> key type
 */
public final class QuadraticProbe<K> implements ProbingStrategy<K> {
    @Override
    public long offset(K key, int attempt, int capacity) {
        long x = attempt;
        return (x * x + x) / 2;
    }
}
