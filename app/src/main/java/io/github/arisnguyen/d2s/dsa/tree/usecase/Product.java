package io.github.arisnguyen.d2s.dsa.tree.usecase;

import java.util.Objects;

/**
 * A catalogue product.
 *
 * @param sku        unique, non-blank identifier
 * @param name       display name
 * @param priceCents price in minor currency units (cents), never negative
 */
public record Product(String sku, String name, long priceCents) {
    public Product {
        Objects.requireNonNull(sku, "sku must not be null");
        Objects.requireNonNull(name, "name must not be null");
        if (sku.isBlank())
            throw new IllegalArgumentException("sku must not be blank");
        if (priceCents < 0)
            throw new IllegalArgumentException("priceCents must not be negative but was " + priceCents);
    }
}
