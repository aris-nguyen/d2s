package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.util.Objects;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.OpenAddressingHashTableFactory;
import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * Use case: warehouse inventory index keyed by SKU.
 * <p>
 * Problem: order picking, receiving and stock checks all need "what is on hand for this SKU?" in O(1) among
 * hundreds of thousands of products. Entries are small immutable records, so an open-addressing table (quadratic
 * probing on power-of-two capacity) keeps them in flat arrays with good cache locality; discontinued products
 * become tombstones that later inserts reuse.
 * <p>
 * Complexity: {@code register}, {@code receive}, {@code reserve}, {@code lookup}, {@code discontinue} expected
 * O(1); {@code lowStock} O(capacity).
 */
public final class SkuInventoryIndex {
    private final HashTableADT<Sku, StockItem> items =
            OpenAddressingHashTableFactory.<Sku, StockItem>createQuadratic().build();

    /** Adds a new product. @throws IllegalStateException if the SKU is already registered */
    public StockItem register(Sku sku, String name, int initialQuantity) {
        Objects.requireNonNull(sku, "sku must not be null");
        if (this.items.has(sku))
            throw new IllegalStateException("SKU already registered: " + sku);

        StockItem item = new StockItem(sku, name, initialQuantity);
        this.items.insert(sku, item);
        return item;
    }

    /** Adds delivered units. @throws IllegalArgumentException unless units is positive */
    public StockItem receive(Sku sku, int units) {
        if (units <= 0)
            throw new IllegalArgumentException("units must be positive but was " + units);
        StockItem item = require(sku);
        return update(item.withQuantity(Math.addExact(item.quantity(), units)));
    }

    /** Takes units out of stock. @throws InsufficientStockException when not enough are on hand */
    public StockItem reserve(Sku sku, int units) {
        if (units <= 0)
            throw new IllegalArgumentException("units must be positive but was " + units);
        StockItem item = require(sku);
        if (item.quantity() < units)
            throw new InsufficientStockException(sku, units, item.quantity());
        return update(item.withQuantity(item.quantity() - units));
    }

    public Optional<StockItem> lookup(Sku sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        return Optional.ofNullable(this.items.get(sku));
    }

    /** @return true when the product existed and was removed */
    public boolean discontinue(Sku sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        return this.items.remove(sku) != null;
    }

    /** @return products whose quantity is at or below the threshold */
    public ArrayList<StockItem> lowStock(int threshold) {
        ArrayList<StockItem> low = new ArrayList<>();
        for (StockItem item : this.items.values()) {
            if (item.quantity() <= threshold)
                low.add(item);
        }
        return low;
    }

    public int productCount() {
        return this.items.size();
    }

    private StockItem require(Sku sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        StockItem item = this.items.get(sku);
        if (item == null)
            throw new IllegalArgumentException("Unknown SKU: " + sku);
        return item;
    }

    private StockItem update(StockItem item) {
        this.items.insert(item.sku(), item);
        return item;
    }
}
