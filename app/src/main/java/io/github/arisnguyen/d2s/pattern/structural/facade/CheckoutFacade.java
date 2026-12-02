package io.github.arisnguyen.d2s.pattern.structural.facade;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Facade: one call, {@link #checkout}, that hides the orchestration of inventory, payment and
 * shipping, including the compensating rollback when a later step fails.
 *
 * <p><b>Problem solved:</b> without it every caller (web, mobile, back-office) must know the order
 * of the three subsystems and how to undo each one. The facade centralises that knowledge and
 * guarantees all-or-nothing behaviour (a saga with compensation, not a distributed transaction).
 *
 * <p><b>Participants:</b> {@code CheckoutFacade}; subsystems {@link InventoryService},
 * {@link PaymentService}, {@link ShippingService}; value types {@link OrderRequest} and
 * {@link CheckoutResult}. Subsystems stay usable directly - the facade simplifies, it does not
 * forbid.
 *
 * <p><b>When not to use:</b> if callers need fine-grained control of individual steps, or the
 * workflow needs durable recovery after a crash (use an orchestrator/outbox instead - rollback here
 * is in-memory only). Don't let the facade grow business rules; it should only coordinate.
 */
public final class CheckoutFacade {

    private final InventoryService inventory;
    private final PaymentService payment;
    private final ShippingService shipping;

    public CheckoutFacade(InventoryService inventory, PaymentService payment, ShippingService shipping) {
        this.inventory = Objects.requireNonNull(inventory, "inventory must not be null");
        this.payment = Objects.requireNonNull(payment, "payment must not be null");
        this.shipping = Objects.requireNonNull(shipping, "shipping must not be null");
    }

    /**
     * Reserves stock, charges the customer and books shipping. On the first failure everything
     * already done is undone in reverse order.
     *
     * @return {@link CheckoutResult.Confirmed} or {@link CheckoutResult.Failed}; subsystem failures
     *         never escape as exceptions
     */
    public CheckoutResult checkout(OrderRequest order) {
        Objects.requireNonNull(order, "order must not be null");
        var undo = new ArrayList<Compensation>();
        CheckoutResult.Step step = CheckoutResult.Step.INVENTORY;
        try {
            for (OrderRequest.Line line : order.lines()) {
                inventory.reserve(line.sku(), line.quantity());
                undo.add(new Compensation("release " + line.sku(), () -> inventory.release(line.sku(), line.quantity())));
            }

            step = CheckoutResult.Step.PAYMENT;
            String paymentId = payment.charge(order.customerId(), order.total());
            undo.add(new Compensation("refund " + paymentId, () -> payment.refund(paymentId)));

            step = CheckoutResult.Step.SHIPPING;
            String trackingId = shipping.schedule(order.orderId(), order.address());
            return new CheckoutResult.Confirmed(order.orderId(), paymentId, trackingId);
        } catch (SubsystemException e) {
            return new CheckoutResult.Failed(order.orderId(), step, e.getMessage(), rollback(undo));
        }
    }

    /** Runs compensations newest-first; a failing compensation is recorded and does not stop the rest. */
    private static List<String> rollback(List<Compensation> undo) {
        var errors = new ArrayList<String>();
        for (int i = undo.size() - 1; i >= 0; i--) {
            Compensation c = undo.get(i);
            try {
                c.action().run();
            } catch (RuntimeException e) {
                errors.add(c.description() + ": " + e.getMessage());
            }
        }
        return errors;
    }

    private record Compensation(String description, Runnable action) { }
}
