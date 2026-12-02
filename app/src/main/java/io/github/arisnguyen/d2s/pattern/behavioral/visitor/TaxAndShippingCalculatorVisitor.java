package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Objects;

/**
 * Concrete visitor computing tax and shipping per cart line.
 *
 * <ul>
 *   <li>Books: 5% tax, 2.00 flat shipping per unit</li>
 *   <li>Electronics: 15% tax, 10.00 shipping per unit</li>
 *   <li>Food: no tax, 5.00 shipping per unit</li>
 * </ul>
 *
 * <p>Stateless: the result is returned from each visit, so one instance can be
 * shared freely. Tax is rounded half-up to cents per line.
 */
public final class TaxAndShippingCalculatorVisitor implements CartItemVisitor<ItemCharges> {

    private static final BigDecimal BOOK_TAX = new BigDecimal("0.05");
    private static final BigDecimal ELECTRONIC_TAX = new BigDecimal("0.15");
    private static final BigDecimal BOOK_SHIPPING = new BigDecimal("2.00");
    private static final BigDecimal ELECTRONIC_SHIPPING = new BigDecimal("10.00");
    private static final BigDecimal FOOD_SHIPPING = new BigDecimal("5.00");

    @Override
    public ItemCharges visitBook(CartItem.Book book) {
        return charges(book, BOOK_TAX, BOOK_SHIPPING);
    }

    @Override
    public ItemCharges visitElectronic(CartItem.Electronic electronic) {
        return charges(electronic, ELECTRONIC_TAX, ELECTRONIC_SHIPPING);
    }

    @Override
    public ItemCharges visitFood(CartItem.Food food) {
        return charges(food, BigDecimal.ZERO, FOOD_SHIPPING);
    }

    /** Sums the charges of every item in the cart. */
    public ItemCharges chargesFor(Collection<? extends CartItem> items) {
        Objects.requireNonNull(items, "items");
        ItemCharges sum = ItemCharges.ZERO;
        for (CartItem item : items) {
            sum = sum.plus(item.accept(this));
        }
        return sum;
    }

    private static ItemCharges charges(CartItem item, BigDecimal taxRate, BigDecimal shippingPerUnit) {
        BigDecimal tax = item.lineTotal().multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal shipping = shippingPerUnit.multiply(BigDecimal.valueOf(item.quantity()));
        return new ItemCharges(tax, shipping);
    }
}
