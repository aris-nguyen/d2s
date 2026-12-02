package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Strategy pattern - strategy family #2: how the shipping fee is computed.
 *
 * <p>Being a functional interface, simple strategies are lambdas; the built-in
 * ones are exposed as factory methods.
 *
 * <p><b>When not to use:</b> when fees come from a rate table maintained by
 * business users (model that as data, not code).
 */
@FunctionalInterface
public interface ShippingFeeStrategy {

    /** Computes the fee, never negative. */
    BigDecimal fee(Parcel parcel);

    /** Flat fee plus a per-kilogram rate. */
    static ShippingFeeStrategy weightBased(BigDecimal base, BigDecimal perKg) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(perKg, "perKg");
        return parcel -> base.add(perKg.multiply(parcel.weightKg()));
    }

    /** Free above the threshold, otherwise delegates to another strategy. */
    static ShippingFeeStrategy freeOver(BigDecimal threshold, ShippingFeeStrategy otherwise) {
        Objects.requireNonNull(threshold, "threshold");
        Objects.requireNonNull(otherwise, "otherwise");
        return parcel -> parcel.subtotal().compareTo(threshold) >= 0 ? BigDecimal.ZERO : otherwise.fee(parcel);
    }
}
