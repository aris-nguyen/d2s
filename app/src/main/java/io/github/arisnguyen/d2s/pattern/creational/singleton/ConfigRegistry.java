package io.github.arisnguyen.d2s.pattern.creational.singleton;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Process-wide application configuration registry (initialization-on-demand holder idiom).
 *
 * <p><b>Problem solved:</b> many components (HTTP clients, schedulers, feature code) need the same
 * configuration values, and loading/parsing them more than once would let copies drift apart.
 * A single registry guarantees one shared, consistent view.
 *
 * <p><b>Participants:</b> {@code ConfigRegistry} is the singleton. The nested {@code Holder} class
 * defers creation until first use and relies on JVM class-initialisation guarantees, so no
 * explicit locking or {@code volatile} is needed. Storage is a {@link ConcurrentHashMap}, so
 * reads and writes are safe from any thread.
 *
 * <p><b>When not to use:</b> a singleton is global mutable state. Prefer passing a
 * {@code ConfigRegistry} (or a narrower interface) through constructors so tests can substitute
 * it; use the singleton only at the composition root. Do not use it when each tenant, request or
 * test needs its own configuration.
 */
public final class ConfigRegistry {

    private final Map<String, String> values = new ConcurrentHashMap<>();

    private ConfigRegistry() {
    }

    /** Returns the one and only registry; created lazily and thread-safely on first call. */
    public static ConfigRegistry getInstance() {
        return Holder.INSTANCE;
    }

    /** Sets or replaces a value. */
    public void put(String key, String value) {
        values.put(requireKey(key), Objects.requireNonNull(value, "value must not be null"));
    }

    /** Returns the value for {@code key}, if present. */
    public Optional<String> find(String key) {
        return Optional.ofNullable(values.get(requireKey(key)));
    }

    /**
     * Returns the value for {@code key}.
     *
     * @throws IllegalStateException if the key is missing
     */
    public String require(String key) {
        return find(key).orElseThrow(() -> new IllegalStateException("Missing configuration key: " + key));
    }

    /** Returns the integer value of {@code key}, or {@code defaultValue} when absent. */
    public int getInt(String key, int defaultValue) {
        return find(key).map(v -> parseInt(key, v)).orElse(defaultValue);
    }

    /** Returns an immutable point-in-time copy of all entries. */
    public Map<String, String> snapshot() {
        return Map.copyOf(values);
    }

    /** Removes all entries; intended for tests and controlled reloads. */
    public void clear() {
        values.clear();
    }

    private static int parseInt(String key, String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Configuration key '" + key + "' is not an integer: " + raw, e);
        }
    }

    private static String requireKey(String key) {
        Objects.requireNonNull(key, "key must not be null");
        if (key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        return key;
    }

    private static final class Holder {
        private static final ConfigRegistry INSTANCE = new ConfigRegistry();
    }
}
