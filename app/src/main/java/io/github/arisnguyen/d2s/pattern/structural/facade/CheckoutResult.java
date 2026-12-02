package io.github.arisnguyen.d2s.pattern.structural.facade;

import java.util.List;
import java.util.Objects;

/** Outcome of {@link CheckoutFacade#checkout}: either {@link Confirmed} or {@link Failed}. */
public sealed interface CheckoutResult {

    String orderId();

    /** All steps succeeded. */
    record Confirmed(String orderId, String paymentId, String trackingId) implements CheckoutResult {
        public Confirmed {
            Objects.requireNonNull(orderId, "orderId must not be null");
            Objects.requireNonNull(paymentId, "paymentId must not be null");
            Objects.requireNonNull(trackingId, "trackingId must not be null");
        }
    }

    /**
     * A step failed and every earlier step was compensated.
     *
     * @param failedStep         the step that failed
     * @param reason             why it failed
     * @param compensationErrors problems met while rolling back (empty when the rollback was clean)
     */
    record Failed(String orderId, Step failedStep, String reason, List<String> compensationErrors)
            implements CheckoutResult {
        public Failed {
            Objects.requireNonNull(orderId, "orderId must not be null");
            Objects.requireNonNull(failedStep, "failedStep must not be null");
            Objects.requireNonNull(reason, "reason must not be null");
            compensationErrors = List.copyOf(compensationErrors);
        }
    }

    /** Checkout steps in execution order. */
    enum Step { INVENTORY, PAYMENT, SHIPPING }
}
