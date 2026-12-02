package io.github.arisnguyen.d2s.pattern.structural.facade;

import java.math.BigDecimal;

/** Subsystem: card charging. */
public interface PaymentService {

    /**
     * Charges the customer.
     *
     * @return the payment id needed to refund later
     * @throws SubsystemException if the charge is declined
     */
    String charge(String customerId, BigDecimal amount);

    /** Compensation for {@link #charge}. */
    void refund(String paymentId);
}
