package io.github.arisnguyen.d2s.dsa.list.arraylist.usecase;

import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * Shopping cart backed by the repository's {@link ArrayList}.
 *
 * <p>
 * <b>Why an array list:</b> a cart is small, rendered in insertion order and
 * read by position on every page view (line N, page P), while writes are rare
 * and touch one line. O(1) indexed reads and cache-friendly iteration beat the
 * O(n) shifting cost at this scale.
 *
 * <p>
 * <b>Complexity</b> (n = number of lines): {@code addItem}, {@code updateQuantity},
 * {@code removeItem}: O(n) (SKU lookup + possible shift); {@code lineAt}: O(1);
 * {@code page}: O(pageSize); {@code totalCents}: O(n).
 */
public final class ShoppingCart {

    private final ArrayList<CartItem> lines = new ArrayList<>();

    /**
     * Adds an item; if the SKU is already in the cart the quantities are merged
     * and the line keeps its position.
     *
     * @throws IllegalArgumentException if the SKU exists with a different price
     */
    public void addItem(CartItem item) {
        Objects.requireNonNull(item, "item must not be null");
        int index = indexOfSku(item.sku());
        if (index < 0) {
            lines.addLast(item);
            return;
        }
        CartItem existing = lines.get(index);
        if (existing.unitPriceCents() != item.unitPriceCents()) {
            throw new IllegalArgumentException("Price mismatch for SKU " + item.sku() + ": cart has "
                    + existing.unitPriceCents() + ", got " + item.unitPriceCents());
        }
        lines.set(index, existing.withQuantity(Math.addExact(existing.quantity(), item.quantity())));
    }

    /**
     * Sets the quantity of an existing line; a quantity of 0 removes the line.
     *
     * @throws IllegalArgumentException if the SKU is not in the cart or quantity is negative
     */
    public void updateQuantity(String sku, int quantity) {
        Objects.requireNonNull(sku, "sku must not be null");
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must not be negative: " + quantity);
        }
        int index = requireSku(sku);
        if (quantity == 0) {
            lines.removeAt(index);
        } else {
            lines.set(index, lines.get(index).withQuantity(quantity));
        }
    }

    /**
     * Removes a line.
     *
     * @return the removed line
     * @throws IllegalArgumentException if the SKU is not in the cart
     */
    public CartItem removeItem(String sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        return lines.removeAt(requireSku(sku));
    }

    /** Removes every line. */
    public void clear() {
        lines.clear();
    }

    /** Number of distinct lines. */
    public int lineCount() {
        return lines.size();
    }

    /** Sum of units across all lines. */
    public int unitCount() {
        int units = 0;
        for (CartItem line : lines) {
            units = Math.addExact(units, line.quantity());
        }
        return units;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** Line at a zero-based position. O(1). */
    public CartItem lineAt(int index) {
        return lines.get(index);
    }

    /** Grand total in cents. */
    public long totalCents() {
        long total = 0;
        for (CartItem line : lines) {
            total = Math.addExact(total, line.lineTotalCents());
        }
        return total;
    }

    /**
     * Returns one page of lines; a page past the end is empty rather than an
     * error so that clients can probe safely.
     *
     * @param pageNumber zero-based page
     * @param pageSize   lines per page, at least 1
     */
    public Page<CartItem> page(int pageNumber, int pageSize) {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("pageNumber must not be negative: " + pageNumber);
        }
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be at least 1: " + pageSize);
        }
        long from = (long) pageNumber * pageSize;
        int to = (int) Math.min(from + pageSize, lines.size());
        ArrayList<CartItem> slice = new ArrayList<>(pageSize);
        for (int i = (int) Math.min(from, lines.size()); i < to; i++) {
            slice.addLast(lines.get(i));
        }
        return new Page<>(slice, pageNumber, pageSize, lines.size());
    }

    private int indexOfSku(String sku) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).sku().equals(sku)) {
                return i;
            }
        }
        return -1;
    }

    private int requireSku(String sku) {
        int index = indexOfSku(sku);
        if (index < 0) {
            throw new IllegalArgumentException("SKU not in cart: " + sku);
        }
        return index;
    }
}
