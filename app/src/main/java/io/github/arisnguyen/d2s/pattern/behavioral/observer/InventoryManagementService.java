package io.github.arisnguyen.d2s.pattern.behavioral.observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Concrete observer that holds stock when an order is paid and releases it on cancellation. */
public final class InventoryManagementService implements OrderObserver {
    private final List<String> inventoryActions = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void onOrderEvent(OrderEvent event) {
        switch (event.status()) {
            case PAID -> inventoryActions.add("Hold stock for order: " + event.orderId());
            case CANCELLED -> inventoryActions.add("Release stock for cancelled order: " + event.orderId());
            default -> { }
        }
    }

    /** Snapshot of the actions recorded so far. */
    public List<String> inventoryActions() {
        synchronized (inventoryActions) {
            return List.copyOf(inventoryActions);
        }
    }
}
