package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.separatechaining.SeparateChainingHashTable;

/**
 * Use case: word-frequency counter for text analytics (search-index statistics, trending terms, spam filters).
 * <p>
 * Problem: count occurrences of every distinct word in a large stream of text in a single pass. The number of
 * distinct words is unknown up front and grows as text is added, so separate chaining is a good fit: it degrades
 * smoothly instead of failing when the table gets crowded, and nothing is ever deleted (no tombstones needed).
 * <p>
 * Complexity: {@code add} O(w) expected for w words; {@code countOf} expected O(1); {@code top(n)} O(d log d)
 * for d distinct words.
 */
public final class WordFrequencyCounter {
    private final HashTableADT<String, Integer> counts = new SeparateChainingHashTable<>();
    private long totalWords;

    /** Tokenises the text into lower-case words (letters, digits and apostrophes) and counts them. */
    public void add(String text) {
        Objects.requireNonNull(text, "text must not be null");
        for (String token : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}']+")) {
            if (token.isEmpty())
                continue;
            this.counts.merge(token, 1, Integer::sum);
            this.totalWords++;
        }
    }

    /** @return how many times the word occurred (case-insensitive), 0 when never seen */
    public int countOf(String word) {
        Objects.requireNonNull(word, "word must not be null");
        return this.counts.getOrDefault(word.toLowerCase(Locale.ROOT), 0);
    }

    public int distinctWords() {
        return this.counts.size();
    }

    public long totalWords() {
        return this.totalWords;
    }

    /**
     * @param n how many entries to return, must not be negative
     * @return the n most frequent words, ties broken alphabetically
     */
    public List<WordCount> top(int n) {
        if (n < 0)
            throw new IllegalArgumentException("n must not be negative but was " + n);

        java.util.ArrayList<WordCount> all = new java.util.ArrayList<>(this.counts.size());
        for (String word : this.counts)
            all.add(new WordCount(word, this.counts.get(word)));
        all.sort(Comparator.comparingInt(WordCount::count).reversed().thenComparing(WordCount::word));
        return List.copyOf(all.subList(0, Math.min(n, all.size())));
    }
}
