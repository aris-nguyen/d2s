package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Visitor pattern - the element hierarchy: lines of a shopping cart.
 *
 * <p><b>Problem:</b> tax, shipping, labelling, export ... are separate
 * concerns that each depend on the concrete item type. Putting them all in the
 * items bloats the domain model; {@code instanceof} chains silently miss new
 * item types.
 *
 * <p><b>Participants:</b> {@code CartItem} (sealed element) with the records
 * {@link Book}, {@link Electronic} and {@link Food}; {@link CartItemVisitor}
 * (generic visitor returning {@code R}); {@link TaxAndShippingCalculatorVisitor},
 * {@link ItemLabelVisitor} (concrete visitors).
 *
 * <p>Because the hierarchy is sealed and the visitor has one method per
 * permitted type, adding an item type breaks compilation of every visitor
 * until it is handled. The trade-off: adding a new <em>item type</em> is
 * expensive, adding a new <em>operation</em> is cheap.
 *
 * <p><b>When not to use:</b> when item types change more often than
 * operations (prefer polymorphic methods on the items), or when Java 21
 * pattern matching over a sealed type with an exhaustive {@code switch} is
 * enough and no double dispatch is needed.
 */
public sealed interface CartItem permits CartItem.Book, CartItem.Electronic, CartItem.Food {

    /** Name shown to the customer. */
    String name();

    /** Unit price, not negative. */
    BigDecimal unitPrice();

    /** Number of units, at least one. */
    int quantity();

    /** Double dispatch entry point. */
    <R> R accept(CartItemVisitor<R> visitor);

    /** Line value before tax and shipping. */
    default BigDecimal lineTotal() {
        return unitPrice().multiply(BigDecimal.valueOf(quantity()));
    }

    /** A printed book: low tax, flat shipping. */
    record Book(String name, BigDecimal unitPrice, int quantity) implements CartItem {
        public Book {
            validate(name, unitPrice, quantity);
        }

        @Override
        public <R> R accept(CartItemVisitor<R> visitor) {
            return visitor.visitBook(this);
        }
    }

    /** A fragile electronic device: standard tax, insured shipping. */
    record Electronic(String name, BigDecimal unitPrice, int quantity) implements CartItem {
        public Electronic {
            validate(name, unitPrice, quantity);
        }

        @Override
        public <R> R accept(CartItemVisitor<R> visitor) {
            return visitor.visitElectronic(this);
        }
    }

    /** Groceries: untaxed, refrigerated shipping. */
    record Food(String name, BigDecimal unitPrice, int quantity) implements CartItem {
        public Food {
            validate(name, unitPrice, quantity);
        }

        @Override
        public <R> R accept(CartItemVisitor<R> visitor) {
            return visitor.visitFood(this);
        }
    }

    private static void validate(String name, BigDecimal unitPrice, int quantity) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (unitPrice.signum() < 0) {
            throw new IllegalArgumentException("unitPrice must not be negative: " + unitPrice);
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be at least 1: " + quantity);
        }
    }
}
