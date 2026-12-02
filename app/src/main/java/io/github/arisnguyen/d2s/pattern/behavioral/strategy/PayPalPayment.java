package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/** Pays through a PayPal account identified by its e-mail address. */
public final class PayPalPayment implements PaymentStrategy {
    public static final String KEY = "paypal";

    @Override
    public String key() {
        return KEY;
    }

    /**
     * @param account the PayPal account e-mail
     */
    @Override
    public PaymentReceipt pay(BigDecimal amount, String account) {
        PaymentReceipt.requirePositive(amount);
        if (!Objects.requireNonNull(account, "account").contains("@")) {
            throw new IllegalArgumentException("PayPal account must be an e-mail: " + account);
        }
        return new PaymentReceipt(KEY, amount, "Paid " + amount + " using PayPal " + account);
    }
}
