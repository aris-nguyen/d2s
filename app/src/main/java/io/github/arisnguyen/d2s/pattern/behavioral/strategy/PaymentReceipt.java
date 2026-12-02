package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Immutable proof of a charge.
 *
 * @param method  key of the strategy that processed it
 * @param amount  amount charged
 * @param details human-readable description with sensitive data masked
 */
public record PaymentReceipt(String method, BigDecimal amount, String details) {
    public PaymentReceipt {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(details, "details");
    }

    /** Validates that a payment amount is strictly positive. */
    static BigDecimal requirePositive(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
        return amount;
    }
}
