package io.github.arisnguyen.d2s.pattern.structural.composite;

import java.math.BigDecimal;
import java.util.stream.Stream;

/**
 * Component: anything that can be put in a shopping cart and priced - a single product or a
 * (possibly nested) bundle of products.
 *
 * <p><b>Problem solved (Composite):</b> checkout, invoicing and reporting code should compute the
 * price of "a thing" without caring whether it is a laptop or a "Work-from-home kit" containing a
 * laptop, a desk and a nested "Cable pack". Both are treated uniformly through this interface.
 *
 * <p><b>Participants:</b> {@code CatalogItem} (Component), {@link Product} (Leaf),
 * {@link Bundle} (Composite). The hierarchy is sealed so every consumer can switch exhaustively.
 *
 * <p><b>When not to use:</b> when the structure is flat, or when leaves and composites have very
 * different operations (a forced common interface then leaks meaningless methods). Also avoid for
 * graphs with sharing or cycles; this tree is immutable and built bottom-up so cycles cannot occur.
 */
public sealed interface CatalogItem permits Product, Bundle {

    /** Display name. */
    String name();

    /** Price of this item including any bundle discounts, scaled to two decimals. */
    BigDecimal price();

    /** All leaf products contained in this item, depth-first (a product yields itself). */
    Stream<Product> products();

    /** Multi-line tree rendering, one line per node, children indented. */
    default String describe() {
        var sb = new StringBuilder();
        render(sb, 0);
        return sb.toString().stripTrailing();
    }

    /** Appends this node and its descendants to {@code sb} at the given depth. */
    void render(StringBuilder sb, int depth);
}
