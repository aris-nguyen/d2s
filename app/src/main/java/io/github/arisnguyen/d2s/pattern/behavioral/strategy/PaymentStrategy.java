package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;

/**
 * Strategy pattern - strategy family #1: how an order is paid.
 *
 * <p><b>Problem:</b> a checkout must support several payment methods chosen
 * by the customer at runtime without a growing {@code switch} in the checkout.
 *
 * <p><b>Participants:</b> {@code PaymentStrategy} (strategy),
 * {@link CreditCardPayment} and {@link PayPalPayment} (concrete strategies),
 * {@link StrategyRegistry} (runtime lookup by key), {@link CheckoutService}
 * (context).
 *
 * <p>Strategies are stateless and shared; per-customer data travels as an argument.
 *
 * <p><b>When not to use:</b> when the algorithm never varies, or when the
 * variation is a single value (pass a parameter instead).
 */
public interface PaymentStrategy {

    /** Stable key used by {@link StrategyRegistry}, for example {@code "credit-card"}. */
    String key();

    /**
     * Charges the amount.
     *
     * @param amount  positive amount in the shop currency
     * @param account customer-side identifier: card number, PayPal e-mail, ...
     * @return proof of the charge
     * @throws IllegalArgumentException if the amount or account is invalid
     */
    PaymentReceipt pay(BigDecimal amount, String account);
}
