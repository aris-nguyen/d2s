package io.github.arisnguyen.d2s.dsa.tree.usecase;

import java.util.Objects;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.separatechaining.SeparateChainingHashTable;
import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;
import io.github.arisnguyen.d2s.dsa.tree.BinarySearchTree;
import io.github.arisnguyen.d2s.dsa.tree.TreeADT;

/**
 * Use case: product price-range search for a shop front end ("laptops between 500 and 900", "best you can get
 * for 300").
 * <p>
 * Problem: a hash table finds a product by SKU but cannot answer price questions; scanning every product per
 * query is O(n). Keeping a search tree ordered by price turns an interval query into O(h + k) and "nearest price"
 * questions into O(h) using {@code floor}/{@code ceiling}. A hash table keyed by SKU complements the tree for
 * O(1) lookup and removal by id.
 * <p>
 * Complexity: {@code add}/{@code remove}/{@code bestWithinBudget}/{@code cheapestAtLeast} O(h) (h = tree height,
 * O(log n) for varied insertion order); {@code searchByPrice} O(h + k) for k results.
 */
public final class ProductCatalog {
    private final TreeADT<PriceKey> byPrice = new BinarySearchTree<>();
    private final HashTableADT<String, Product> bySku = new SeparateChainingHashTable<>();

    /** @throws IllegalStateException if a product with the same SKU exists */
    public void add(Product product) {
        Objects.requireNonNull(product, "product must not be null");
        if (this.bySku.has(product.sku()))
            throw new IllegalStateException("Duplicate SKU: " + product.sku());

        this.bySku.insert(product.sku(), product);
        this.byPrice.add(PriceKey.of(product));
    }

    /** @return true when the product existed and was removed */
    public boolean remove(String sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        Product removed = this.bySku.remove(sku);
        if (removed == null)
            return false;
        this.byPrice.remove(PriceKey.of(removed));
        return true;
    }

    public Optional<Product> findBySku(String sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        return Optional.ofNullable(this.bySku.get(sku));
    }

    /**
     * @return products priced within {@code [minCents, maxCents]}, cheapest first
     * @throws IllegalArgumentException if min is greater than max
     */
    public ArrayList<Product> searchByPrice(long minCents, long maxCents) {
        if (minCents > maxCents)
            throw new IllegalArgumentException("minCents (" + minCents + ") must not exceed maxCents (" + maxCents + ")");

        ArrayList<Product> result = new ArrayList<>();
        for (PriceKey key : this.byPrice.range(PriceKey.lowestAt(minCents), PriceKey.highestAt(maxCents)))
            result.add(this.bySku.get(key.sku()));
        return result;
    }

    /** @return the most expensive product that still fits the budget */
    public Optional<Product> bestWithinBudget(long budgetCents) {
        return this.byPrice.floor(PriceKey.highestAt(budgetCents)).map(key -> this.bySku.get(key.sku()));
    }

    /** @return the cheapest product priced at or above the given price */
    public Optional<Product> cheapestAtLeast(long minCents) {
        return this.byPrice.ceiling(PriceKey.lowestAt(minCents)).map(key -> this.bySku.get(key.sku()));
    }

    public int size() {
        return this.bySku.size();
    }
}
