package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.Objects;

/** Rejects orders where any line asks for more than the available stock. */
public final class InventoryCheckHandler implements OrderValidationHandler {

    static final String CODE = "OUT_OF_STOCK";
    private final InventoryLookup inventory;

    public InventoryCheckHandler(InventoryLookup inventory) {
        this.inventory = Objects.requireNonNull(inventory, "inventory");
    }

    @Override
    public ValidationResult handle(OrderRequest request, ValidationChain next) {
        for (OrderRequest.OrderLine line : request.lines()) {
            int available = inventory.availableUnits(line.sku());
            if (available < line.quantity()) {
                return ValidationResult.rejected(CODE, "Inventory check failed: Insufficient stock for "
                        + line.sku() + " (Available: " + available + ", Requested: " + line.quantity() + ")");
            }
        }
        return next.proceed(request);
    }
}
