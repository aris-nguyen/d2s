package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Stock keeping unit code in the form {@code ABC-1234} (three capital letters, dash, four digits).
 *
 * @param value the canonical code
 */
public record Sku(String value) {
    private static final Pattern FORMAT = Pattern.compile("[A-Z]{3}-\\d{4}");

    public Sku {
        Objects.requireNonNull(value, "value must not be null");
        if (!FORMAT.matcher(value).matches())
            throw new IllegalArgumentException("SKU must look like ABC-1234 but was '" + value + "'");
    }

    @Override
    public String toString() {
        return this.value;
    }
}
