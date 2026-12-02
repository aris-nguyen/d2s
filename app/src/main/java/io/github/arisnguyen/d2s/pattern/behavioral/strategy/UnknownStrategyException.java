package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.util.Set;

/** Thrown when a strategy key is not registered. */
public final class UnknownStrategyException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public UnknownStrategyException(String key, Set<String> available) {
        super("Unknown strategy '" + key + "', available: " + available);
    }
}
