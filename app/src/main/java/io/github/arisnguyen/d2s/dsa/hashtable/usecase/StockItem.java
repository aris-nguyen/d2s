package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.util.Objects;

/**
 * Immutable inventory record; updates produce a new instance.
 *
 * @param sku      product code
 * @param name     display name
 * @param quantity units on hand, never negative
 */
public record StockItem(Sku sku, String name, int quantity) {
    public StockItem {
        Objects.requireNonNull(sku, "sku must not be null");
        Objects.requireNonNull(name, "name must not be null");
        if (quantity < 0)
            throw new IllegalArgumentException("quantity must not be negative but was " + quantity);
    }

    public StockItem withQuantity(int newQuantity) {
        return new StockItem(this.sku, this.name, newQuantity);
    }
}
