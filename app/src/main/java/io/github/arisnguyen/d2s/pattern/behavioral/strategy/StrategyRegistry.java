package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Immutable lookup of strategies by key, so the concrete strategy can be chosen
 * from request data (a form field, a header, a config value).
 *
 * @param <S> strategy type
 */
public final class StrategyRegistry<S> {
    private final Map<String, S> strategies;

    private StrategyRegistry(Map<String, S> strategies) {
        this.strategies = strategies;
    }

    /** Creates a mutable builder. */
    public static <S> Builder<S> builder() {
        return new Builder<>();
    }

    /**
     * @throws UnknownStrategyException if nothing is registered under the key
     */
    public S require(String key) {
        Objects.requireNonNull(key, "key");
        S strategy = strategies.get(key);
        if (strategy == null) {
            throw new UnknownStrategyException(key, keys());
        }
        return strategy;
    }

    /** Sorted, unmodifiable view of the registered keys. */
    public Set<String> keys() {
        return strategies.keySet();
    }

    /** Collects strategies before the registry is frozen. */
    public static final class Builder<S> {
        private final Map<String, S> map = new TreeMap<>();

        /** @throws IllegalArgumentException if the key is already taken */
        public Builder<S> register(String key, S strategy) {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(strategy, "strategy");
            if (map.putIfAbsent(key, strategy) != null) {
                throw new IllegalArgumentException("Strategy already registered: " + key);
            }
            return this;
        }

        public StrategyRegistry<S> build() {
            return new StrategyRegistry<>(java.util.Collections.unmodifiableMap(new TreeMap<>(map)));
        }
    }
}
