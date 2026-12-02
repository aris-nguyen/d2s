package io.github.arisnguyen.d2s.dsa.list.arraylist.usecase;

import java.util.Objects;

/**
 * One line of a shopping cart. Immutable value object; money is kept in minor
 * units (cents) to avoid floating-point rounding errors.
 *
 * @param sku            stock-keeping unit, the identity of the product
 * @param name           display name
 * @param unitPriceCents price of one unit in cents, never negative
 * @param quantity       number of units, at least 1
 */
public record CartItem(String sku, String name, long unitPriceCents, int quantity) {

    public CartItem {
        Objects.requireNonNull(sku, "sku must not be null");
        Objects.requireNonNull(name, "name must not be null");
        if (sku.isBlank()) {
            throw new IllegalArgumentException("sku must not be blank");
        }
        if (unitPriceCents < 0) {
            throw new IllegalArgumentException("unitPriceCents must not be negative: " + unitPriceCents);
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1: " + quantity);
        }
    }

    /** Total for this line (unit price times quantity) in cents. */
    public long lineTotalCents() {
        return Math.multiplyExact(unitPriceCents, (long) quantity);
    }

    /** Copy of this line with a different quantity. */
    public CartItem withQuantity(int newQuantity) {
        return new CartItem(sku, name, unitPriceCents, newQuantity);
    }
}
