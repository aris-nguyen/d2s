package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/** Pays by credit card; only the last four digits ever appear in receipts. */
public final class CreditCardPayment implements PaymentStrategy {
    public static final String KEY = "credit-card";

    @Override
    public String key() {
        return KEY;
    }

    /**
     * @param account card number, 12-19 digits, optionally separated by spaces or dashes
     */
    @Override
    public PaymentReceipt pay(BigDecimal amount, String account) {
        PaymentReceipt.requirePositive(amount);
        String digits = Objects.requireNonNull(account, "account").replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{12,19}")) {
            throw new IllegalArgumentException("card number must contain 12-19 digits");
        }
        String last4 = digits.substring(digits.length() - 4);
        return new PaymentReceipt(KEY, amount, "Paid " + amount + " using Credit Card ****" + last4);
    }
}
