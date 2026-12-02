package io.github.arisnguyen.d2s.pattern.structural.composite;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Leaf: a single sellable product with a fixed list price.
 *
 * @param name      non-blank display name
 * @param listPrice non-negative list price
 */
public record Product(String name, BigDecimal listPrice) implements CatalogItem {

    public Product {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(listPrice, "listPrice must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (listPrice.signum() < 0) {
            throw new IllegalArgumentException("listPrice must not be negative: " + listPrice);
        }
        listPrice = listPrice.setScale(2, RoundingMode.HALF_UP);
    }

    public static Product of(String name, String listPrice) {
        return new Product(name, new BigDecimal(listPrice));
    }

    @Override
    public BigDecimal price() {
        return listPrice;
    }

    @Override
    public Stream<Product> products() {
        return Stream.of(this);
    }

    @Override
    public void render(StringBuilder sb, int depth) {
        sb.append("  ".repeat(depth)).append(name).append(" - ").append(listPrice).append('\n');
    }
}
