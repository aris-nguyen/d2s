package io.github.arisnguyen.d2s.pattern.structural.facade;

/** Subsystem: stock reservation. */
public interface InventoryService {

    /**
     * Holds {@code quantity} units of {@code sku} for an order.
     *
     * @throws SubsystemException if there is not enough stock
     */
    void reserve(String sku, int quantity);

    /** Compensation for {@link #reserve}: returns the held units to stock. */
    void release(String sku, int quantity);
}
