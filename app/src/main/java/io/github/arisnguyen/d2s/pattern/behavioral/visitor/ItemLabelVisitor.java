package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

/**
 * Second visitor over the same hierarchy, returning a different result type
 * ({@code String}) to show that new operations need no change to the items.
 */
public final class ItemLabelVisitor implements CartItemVisitor<String> {

    @Override
    public String visitBook(CartItem.Book book) {
        return "[BOOK] " + book.name() + " x" + book.quantity();
    }

    @Override
    public String visitElectronic(CartItem.Electronic electronic) {
        return "[ELECTRONIC] " + electronic.name() + " x" + electronic.quantity();
    }

    @Override
    public String visitFood(CartItem.Food food) {
        return "[FOOD] " + food.name() + " x" + food.quantity();
    }
}
