package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.util.Objects;

/**
 * Stock keeping unit: a typed, validated product identifier (replaces raw {@code String} keys).
 *
 * @param value non-blank identifier, e.g. {@code LAPTOP}
 */
public record Sku(String value) {

    public Sku {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("SKU must not be blank");
        }
    }

    public static Sku of(String value) {
        return new Sku(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
