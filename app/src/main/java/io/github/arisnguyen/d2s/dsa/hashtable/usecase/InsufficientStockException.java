package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

/** Thrown when more units are requested than are on hand. */
public final class InsufficientStockException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(Sku sku, int requested, int available) {
        super("Cannot reserve " + requested + " of " + sku + ": only " + available + " available");
    }
}
