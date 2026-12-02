package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;

public final class StrategyMain {
    private StrategyMain() {
    }

    public static StrategyRegistry<PaymentStrategy> paymentRegistry() {
        return StrategyRegistry.<PaymentStrategy>builder()
                .register(CreditCardPayment.KEY, new CreditCardPayment())
                .register(PayPalPayment.KEY, new PayPalPayment())
                .build();
    }

    public static StrategyRegistry<ShippingFeeStrategy> shippingRegistry() {
        ShippingFeeStrategy standard = ShippingFeeStrategy.weightBased(new BigDecimal("3.00"), new BigDecimal("0.50"));
        return StrategyRegistry.<ShippingFeeStrategy>builder()
                .register("standard", ShippingFeeStrategy.freeOver(new BigDecimal("100"), standard))
                .register("express", ShippingFeeStrategy.weightBased(new BigDecimal("9.00"), new BigDecimal("1.50")))
                .build();
    }

    public static void main(String[] args) {
        CheckoutService service = new CheckoutService(paymentRegistry(), shippingRegistry());

        System.out.println(service.checkout(new CheckoutService.Request(
                new BigDecimal("250.00"), new BigDecimal("2"), "credit-card", "1234-5678-9012-3456", "standard")));
        System.out.println(service.checkout(new CheckoutService.Request(
                new BigDecimal("40.00"), new BigDecimal("2"), "paypal", "user@example.com", "express")));
    }
}
