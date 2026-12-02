package io.github.arisnguyen.d2s.dsa.tree.usecase;

/**
 * Search key ordering products by price, then by SKU so equal prices stay distinct in the tree.
 * <p>
 * A {@code null} SKU is an internal sentinel that sorts after every real SKU of the same price, and an empty SKU
 * sorts before every real one; they let a query express "price >= p" and "price <= p" as plain tree bounds.
 *
 * @param priceCents price in cents
 * @param sku        product SKU, or a bound sentinel
 */
record PriceKey(long priceCents, String sku) implements Comparable<PriceKey> {

    static PriceKey of(Product product) {
        return new PriceKey(product.priceCents(), product.sku());
    }

    /** Sorts before every product priced exactly {@code priceCents}. */
    static PriceKey lowestAt(long priceCents) {
        return new PriceKey(priceCents, "");
    }

    /** Sorts after every product priced exactly {@code priceCents}. */
    static PriceKey highestAt(long priceCents) {
        return new PriceKey(priceCents, null);
    }

    @Override
    public int compareTo(PriceKey other) {
        int byPrice = Long.compare(this.priceCents, other.priceCents);
        if (byPrice != 0)
            return byPrice;
        if (this.sku == null)
            return other.sku == null ? 0 : 1;
        if (other.sku == null)
            return -1;
        return this.sku.compareTo(other.sku);
    }
}
