package io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.probing;

/**
 * Strategy deciding which slots an open-addressing table visits, in order, when the home slot of a key is taken.
 * <p>
 * Implementations are stateless and thread-safe: the offset depends only on the arguments. The table visits
 * slot {@code (home + offset(key, attempt, capacity)) mod capacity} for attempt 0, 1, 2, ...
 * Attempt 0 must yield offset 0 (the home slot).
 *
 * @param <K> key type
 */
public interface ProbingStrategy<K> {
    /**
     * @param key      the key being located
     * @param attempt  zero-based probe number
     * @param capacity current table capacity
     * @return offset from the home slot (before the modulo by capacity)
     */
    long offset(K key, int attempt, int capacity);
}
