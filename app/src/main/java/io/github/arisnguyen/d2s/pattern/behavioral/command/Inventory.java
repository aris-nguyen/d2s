package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Warehouse stock keyed by {@link Sku}. Not thread-safe. */
public final class Inventory {

    private final Map<Sku, Integer> stock;

    /** @param initialStock starting stock levels; copied, values must be non-negative */
    public Inventory(Map<Sku, Integer> initialStock) {
        Objects.requireNonNull(initialStock, "initialStock");
        initialStock.forEach((sku, qty) -> {
            Objects.requireNonNull(sku, "sku");
            if (qty == null || qty < 0) {
                throw new IllegalArgumentException("Invalid stock for " + sku + ": " + qty);
            }
        });
        this.stock = new HashMap<>(initialStock);
    }

    public int available(Sku sku) {
        return stock.getOrDefault(Objects.requireNonNull(sku, "sku"), 0);
    }

    /** Takes units out of stock. @throws InsufficientStockException if not enough units */
    void reserve(Sku sku, int quantity) {
        requirePositive(quantity);
        int current = available(sku);
        if (current < quantity) {
            throw new InsufficientStockException(sku, quantity, current);
        }
        stock.put(sku, current - quantity);
    }

    /** Puts units back into stock. */
    void release(Sku sku, int quantity) {
        requirePositive(quantity);
        stock.merge(sku, quantity, Integer::sum);
    }

    static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive: " + quantity);
        }
    }
}
