package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Strategy pattern - the context. Resolves a payment strategy and a shipping
 * fee strategy from the keys in the request, then charges goods plus shipping.
 *
 * <p>Both registries are injected, so adding a carrier or payment provider
 * never touches this class (open/closed).
 */
public final class CheckoutService {

    /**
     * @param subtotal      goods value, not negative
     * @param weightKg      parcel weight, positive
     * @param paymentMethod key in the payment registry
     * @param account       card number, PayPal e-mail, ...
     * @param shippingMethod key in the shipping registry
     */
    public record Request(BigDecimal subtotal, BigDecimal weightKg, String paymentMethod,
                          String account, String shippingMethod) {
        public Request {
            Objects.requireNonNull(subtotal, "subtotal");
            Objects.requireNonNull(weightKg, "weightKg");
            Objects.requireNonNull(paymentMethod, "paymentMethod");
            Objects.requireNonNull(account, "account");
            Objects.requireNonNull(shippingMethod, "shippingMethod");
        }
    }

    /** Outcome of a checkout. */
    public record Result(BigDecimal shippingFee, BigDecimal total, PaymentReceipt receipt) { }

    private final StrategyRegistry<PaymentStrategy> payments;
    private final StrategyRegistry<ShippingFeeStrategy> shipping;

    public CheckoutService(StrategyRegistry<PaymentStrategy> payments, StrategyRegistry<ShippingFeeStrategy> shipping) {
        this.payments = Objects.requireNonNull(payments, "payments");
        this.shipping = Objects.requireNonNull(shipping, "shipping");
    }

    /**
     * @throws UnknownStrategyException  if a method key is not registered
     * @throws IllegalArgumentException  if amounts or the account are invalid
     */
    public Result checkout(Request request) {
        Objects.requireNonNull(request, "request");
        // Resolve both strategies first so an unknown key never causes a charge.
        PaymentStrategy payment = payments.require(request.paymentMethod());
        ShippingFeeStrategy feeStrategy = shipping.require(request.shippingMethod());

        BigDecimal fee = feeStrategy.fee(new Parcel(request.weightKg(), request.subtotal()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = request.subtotal().add(fee);
        return new Result(fee, total, payment.pay(total, request.account()));
    }
}
