package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing;

import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity.LinearProbingCapacityPolicy;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity.PowerOfTwoCapacityPolicy;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.capacity.PrimeCapacityPolicy;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing.DoubleHashingProbingStrategy;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing.LinearProbe;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing.QuadraticProbe;

/**
 * Ready-made pairings of probing strategy and capacity policy that are known to visit every slot.
 * Each method returns a builder; call {@code build()} to get the table.
 */
public final class OpenAddressingHashTableFactory {
    private OpenAddressingHashTableFactory() {
    }

    /** Linear probing with the given step; capacities are kept coprime with the step. */
    public static <K, V> OpenAddressingHashTable.Builder<K, V> createLinear(int step) {
        return new OpenAddressingHashTable.Builder<>(new LinearProbe<K>(step), new LinearProbingCapacityPolicy(step));
    }

    /** Triangular quadratic probing on power-of-two capacities. */
    public static <K, V> OpenAddressingHashTable.Builder<K, V> createQuadratic() {
        return new OpenAddressingHashTable.Builder<>(new QuadraticProbe<K>(), new PowerOfTwoCapacityPolicy());
    }

    /** Double hashing on prime capacities. */
    public static <K, V> OpenAddressingHashTable.Builder<K, V> createDoubleHashing() {
        return new OpenAddressingHashTable.Builder<>(new DoubleHashingProbingStrategy<K>(), new PrimeCapacityPolicy());
    }
}
