package io.github.arisnguyen.d2s.pattern.creational.singleton;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Feature-flag store implemented as a single-element enum singleton.
 *
 * <p><b>Problem solved:</b> toggling features at runtime must be seen identically by every
 * component. The enum form is the simplest bullet-proof singleton: the JVM guarantees exactly one
 * instance, lazy thread-safe initialisation, and immunity to reflection and serialization attacks.
 *
 * <p><b>Participants:</b> the sole constant {@link #INSTANCE} holds a concurrent flag map.
 *
 * <p><b>When not to use:</b> enums cannot extend a class or be lazily parameterised, so use the
 * holder idiom ({@link ConfigRegistry}) when you need a superclass or constructor arguments.
 * Avoid it where flags must differ per tenant or per test.
 */
public enum FeatureFlags {
    INSTANCE;

    private final Map<String, Boolean> flags = new ConcurrentHashMap<>();

    /** Enables or disables a flag. */
    public void set(String flag, boolean enabled) {
        flags.put(Objects.requireNonNull(flag, "flag must not be null"), enabled);
    }

    /** Returns {@code true} only if the flag was explicitly enabled. */
    public boolean isEnabled(String flag) {
        return flags.getOrDefault(Objects.requireNonNull(flag, "flag must not be null"), false);
    }

    /** Removes all flags; intended for tests. */
    public void reset() {
        flags.clear();
    }
}
