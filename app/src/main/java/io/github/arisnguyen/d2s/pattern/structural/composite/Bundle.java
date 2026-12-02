package io.github.arisnguyen.d2s.pattern.structural.composite;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Composite: a named group of {@link CatalogItem}s sold together with a percentage discount.
 * Bundles may contain other bundles; each level applies its own discount to the sum of its
 * children's already-discounted prices.
 *
 * <p>Instances are immutable: children are defensively copied and must exist before the bundle, so
 * cycles are impossible by construction.
 *
 * @param name            non-blank display name
 * @param discountPercent discount in the range 0..100 applied to the children total
 * @param items           at least one child
 */
public record Bundle(String name, BigDecimal discountPercent, List<CatalogItem> items) implements CatalogItem {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public Bundle {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(discountPercent, "discountPercent must not be null");
        Objects.requireNonNull(items, "items must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (discountPercent.signum() < 0 || discountPercent.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("discountPercent must be within 0..100: " + discountPercent);
        }
        items = List.copyOf(items); // rejects null elements, makes the list unmodifiable
        if (items.isEmpty()) {
            throw new IllegalArgumentException("a bundle needs at least one item");
        }
    }

    public static Bundle of(String name, String discountPercent, CatalogItem... items) {
        return new Bundle(name, new BigDecimal(discountPercent), List.of(items));
    }

    @Override
    public BigDecimal price() {
        BigDecimal total = items.stream().map(CatalogItem::price).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal factor = HUNDRED.subtract(discountPercent).divide(HUNDRED);
        return total.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Stream<Product> products() {
        return items.stream().flatMap(CatalogItem::products);
    }

    @Override
    public void render(StringBuilder sb, int depth) {
        sb.append("  ".repeat(depth)).append(name).append(" [-").append(discountPercent.stripTrailingZeros()
                .toPlainString()).append("%] - ").append(price()).append('\n');
        items.forEach(item -> item.render(sb, depth + 1));
    }
}
