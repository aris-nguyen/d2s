package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.util.Objects;

/** Removes units of a SKU from the cart, releasing stock. */
public final class CancelItemCommand implements OrderCommand {

    private final CartService cart;
    private final Sku sku;
    private final int quantity;

    public CancelItemCommand(CartService cart, Sku sku, int quantity) {
        this.cart = Objects.requireNonNull(cart, "cart");
        this.sku = Objects.requireNonNull(sku, "sku");
        Inventory.requirePositive(quantity);
        this.quantity = quantity;
    }

    @Override
    public void execute() {
        cart.removeItem(sku, quantity);
    }

    @Override
    public void undo() {
        cart.addItem(sku, quantity);
    }

    @Override
    public String description() {
        return "Cancel " + quantity + " x " + sku;
    }
}
