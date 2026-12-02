package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.util.Objects;

/** Adds units of a SKU to the cart, reserving stock. */
public final class AddItemCommand implements OrderCommand {

    private final CartService cart;
    private final Sku sku;
    private final int quantity;

    public AddItemCommand(CartService cart, Sku sku, int quantity) {
        this.cart = Objects.requireNonNull(cart, "cart");
        this.sku = Objects.requireNonNull(sku, "sku");
        Inventory.requirePositive(quantity);
        this.quantity = quantity;
    }

    @Override
    public void execute() {
        cart.addItem(sku, quantity);
    }

    @Override
    public void undo() {
        cart.removeItem(sku, quantity);
    }

    @Override
    public String description() {
        return "Add " + quantity + " x " + sku;
    }
}
