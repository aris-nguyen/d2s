package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.util.Objects;

/**
 * A word together with how many times it occurred.
 *
 * @param word  normalised (lower-case) word
 * @param count occurrences, never negative
 */
public record WordCount(String word, int count) {
    public WordCount {
        Objects.requireNonNull(word, "word must not be null");
        if (count < 0)
            throw new IllegalArgumentException("count must not be negative but was " + count);
    }
}
