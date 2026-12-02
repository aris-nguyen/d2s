package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Strategy: payment and shipping fee")
class StrategyTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Nested
    @DisplayName("payment strategies")
    class Payments {
        @Test
        @DisplayName("credit card masks all but the last four digits")
        void creditCard() {
            PaymentReceipt r = new CreditCardPayment().pay(bd("500"), "1111-2222-3333-4444");
            assertEquals("Paid 500 using Credit Card ****4444", r.details());
            assertEquals("credit-card", r.method());
        }

        @Test
        @DisplayName("paypal charges the given account")
        void paypal() {
            assertEquals("Paid 150 using PayPal test@domain.com",
                    new PayPalPayment().pay(bd("150"), "test@domain.com").details());
        }

        @Test
        @DisplayName("invalid amounts and accounts are rejected")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> new CreditCardPayment().pay(BigDecimal.ZERO, "1111222233334444"));
            assertThrows(IllegalArgumentException.class, () -> new CreditCardPayment().pay(bd("1"), "12"));
            assertThrows(IllegalArgumentException.class, () -> new PayPalPayment().pay(bd("1"), "not-an-email"));
            assertThrows(NullPointerException.class, () -> new PayPalPayment().pay(bd("1"), null));
        }
    }

    @Nested
    @DisplayName("shipping fee strategies")
    class Shipping {
        @Test
        @DisplayName("weight based adds a per-kg rate to the base fee")
        void weightBased() {
            ShippingFeeStrategy s = ShippingFeeStrategy.weightBased(bd("3"), bd("0.5"));
            assertEquals(0, bd("5").compareTo(s.fee(new Parcel(bd("4"), bd("10")))));
        }

        @Test
        @DisplayName("free over threshold, otherwise delegates")
        void freeOver() {
            ShippingFeeStrategy s = ShippingFeeStrategy.freeOver(bd("100"), p -> bd("7"));
            assertEquals(0, BigDecimal.ZERO.compareTo(s.fee(new Parcel(bd("1"), bd("100")))));
            assertEquals(0, bd("7").compareTo(s.fee(new Parcel(bd("1"), bd("99.99")))));
        }
    }

    @Nested
    @DisplayName("registry and checkout")
    class Checkout {
        private CheckoutService service;

        @BeforeEach
        void setUp() {
            service = new CheckoutService(StrategyMain.paymentRegistry(), StrategyMain.shippingRegistry());
        }

        @Test
        @DisplayName("strategies are selected at runtime by key")
        void selectsByKey() {
            CheckoutService.Result standard = service.checkout(new CheckoutService.Request(
                    bd("40.00"), bd("2"), "paypal", "a@b.com", "standard"));
            CheckoutService.Result express = service.checkout(new CheckoutService.Request(
                    bd("40.00"), bd("2"), "paypal", "a@b.com", "express"));

            assertEquals(bd("4.00"), standard.shippingFee());
            assertEquals(bd("44.00"), standard.total());
            assertEquals(bd("12.00"), express.shippingFee());
            assertEquals(bd("52.00"), express.receipt().amount());
        }

        @Test
        @DisplayName("large orders ship free with the standard strategy")
        void freeShipping() {
            CheckoutService.Result r = service.checkout(new CheckoutService.Request(
                    bd("250.00"), bd("2"), "credit-card", "1234567890123456", "standard"));
            assertEquals(bd("0.00"), r.shippingFee());
            assertEquals("Paid 250.00 using Credit Card ****3456", r.receipt().details());
        }

        @Test
        @DisplayName("unknown keys fail with the list of available ones")
        void unknownKey() {
            UnknownStrategyException ex = assertThrows(UnknownStrategyException.class,
                    () -> service.checkout(new CheckoutService.Request(bd("1"), bd("1"), "bitcoin", "x", "standard")));
            assertEquals(true, ex.getMessage().contains("credit-card"));
        }

        @Test
        @DisplayName("registry rejects duplicate keys and exposes sorted keys")
        void registry() {
            assertEquals(Set.of("express", "standard"), StrategyMain.shippingRegistry().keys());
            assertThrows(IllegalArgumentException.class, () -> StrategyRegistry.<String>builder()
                    .register("a", "x").register("a", "y"));
            assertThrows(NullPointerException.class, () -> new CheckoutService(null, StrategyMain.shippingRegistry()));
        }
    }
}
