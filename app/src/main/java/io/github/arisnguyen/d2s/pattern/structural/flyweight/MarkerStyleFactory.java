package io.github.arisnguyen.d2s.pattern.structural.flyweight;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Flyweight Factory: returns one shared {@link MarkerStyle} per distinct (category, color, size)
 * and records how much sharing actually happens, so reuse is measurable.
 *
 * <p>Thread-safe: backed by {@link ConcurrentHashMap#computeIfAbsent}, so concurrent requests for
 * the same style create exactly one instance. The cache is unbounded; that is appropriate only
 * because the number of distinct styles is small by assumption.
 */
public final class MarkerStyleFactory {

    private final Map<MarkerStyle.Key, MarkerStyle> cache = new ConcurrentHashMap<>();
    private final LongAdder requests = new LongAdder();

    /** Returns the shared style for the given look, creating it on first use. */
    public MarkerStyle styleFor(String category, String color, int sizePx) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("category must not be null or blank");
        }
        Objects.requireNonNull(color, "color must not be null");
        requests.increment();
        return cache.computeIfAbsent(new MarkerStyle.Key(category, color, sizePx), MarkerStyleFactory::build);
    }

    /** Number of distinct styles created so far. */
    public int createdCount() {
        return cache.size();
    }

    /** Total number of {@link #styleFor} calls so far. */
    public long requestCount() {
        return requests.sum();
    }

    /** Fraction of requests served from the cache, in {@code [0, 1]}; {@code 0} before any request. */
    public double reuseRatio() {
        long total = requests.sum();
        return total == 0 ? 0.0 : (double) (total - cache.size()) / total;
    }

    private static MarkerStyle build(MarkerStyle.Key key) {
        // Stand-in for expensive work: loading and rasterising an icon asset.
        String svg = "<svg width=\"%1$d\" height=\"%1$d\"><circle fill=\"%2$s\" r=\"%3$d\"/><!-- %4$s --></svg>"
                .formatted(key.sizePx(), key.color(), key.sizePx() / 2, key.category());
        return new MarkerStyle(key.category(), key.color(), key.sizePx(), svg);
    }
}
