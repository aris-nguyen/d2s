package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Receiver of the cart commands: holds the cart and reserves stock from the {@link Inventory}.
 * Not thread-safe.
 */
public final class CartService {

    private final Inventory inventory;
    private final Map<Sku, Integer> cart = new HashMap<>();

    public CartService(Inventory inventory) {
        this.inventory = Objects.requireNonNull(inventory, "inventory");
    }

    public void addItem(Sku sku, int quantity) {
        inventory.reserve(sku, quantity);
        cart.merge(sku, quantity, Integer::sum);
    }

    public void removeItem(Sku sku, int quantity) {
        Inventory.requirePositive(quantity);
        int inCart = cartQuantity(sku);
        if (inCart < quantity) {
            throw new IllegalStateException(
                    "Cannot remove " + quantity + " x " + sku + ": only " + inCart + " in cart");
        }
        if (inCart == quantity) {
            cart.remove(sku);
        } else {
            cart.put(sku, inCart - quantity);
        }
        inventory.release(sku, quantity);
    }

    public int cartQuantity(Sku sku) {
        return cart.getOrDefault(Objects.requireNonNull(sku, "sku"), 0);
    }

    public int stockOf(Sku sku) {
        return inventory.available(sku);
    }

    /** @return immutable snapshot of the cart */
    public Map<Sku, Integer> cart() {
        return Map.copyOf(cart);
    }
}
