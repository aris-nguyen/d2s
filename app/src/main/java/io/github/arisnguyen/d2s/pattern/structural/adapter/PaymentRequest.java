package io.github.arisnguyen.d2s.pattern.structural.adapter;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * Modern, immutable payment request.
 *
 * @param orderId       business identifier of the order being paid
 * @param amount        strictly positive amount; monetary values never use {@code double}
 * @param currency      ISO-4217 currency
 * @param customerEmail receipt address, normalised to an empty string when absent
 */
public record PaymentRequest(String orderId, BigDecimal amount, Currency currency, String customerEmail) {

    public PaymentRequest {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be null or blank");
        }
        Objects.requireNonNull(amount, "amount must not be null");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero but was " + amount);
        }
        Objects.requireNonNull(currency, "currency must not be null");
        customerEmail = Objects.requireNonNullElse(customerEmail, "");
    }

    /** Convenience factory taking the ISO currency code, e.g. {@code "USD"}. */
    public static PaymentRequest of(String orderId, String amount, String currencyCode, String customerEmail) {
        if (currencyCode == null || currencyCode.isBlank()) {
            throw new IllegalArgumentException("currency must not be null or blank");
        }
        return new PaymentRequest(orderId, new BigDecimal(amount), Currency.getInstance(currencyCode), customerEmail);
    }
}
