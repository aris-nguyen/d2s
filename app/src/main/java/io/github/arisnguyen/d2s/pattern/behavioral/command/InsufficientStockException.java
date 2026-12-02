package io.github.arisnguyen.d2s.pattern.behavioral.command;

/** Raised when a cart operation needs more units than the inventory holds. */
public class InsufficientStockException extends IllegalStateException {

    public InsufficientStockException(Sku sku, int requested, int available) {
        super("Insufficient inventory for " + sku + " (requested " + requested + ", available " + available + ")");
    }
}
