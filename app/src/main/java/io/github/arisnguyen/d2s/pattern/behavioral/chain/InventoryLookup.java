package io.github.arisnguyen.d2s.pattern.behavioral.chain;

/** Read-only view of stock levels, injected into {@link InventoryCheckHandler}. */
@FunctionalInterface
public interface InventoryLookup {

    /** @return units available for the SKU, 0 when unknown */
    int availableUnits(String sku);
}
