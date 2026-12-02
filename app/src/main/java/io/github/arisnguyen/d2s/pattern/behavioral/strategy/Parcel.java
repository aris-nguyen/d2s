package io.github.arisnguyen.d2s.pattern.behavioral.strategy;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Input of a {@link ShippingFeeStrategy}.
 *
 * @param weightKg weight in kilograms, positive
 * @param subtotal goods value before shipping, not negative
 */
public record Parcel(BigDecimal weightKg, BigDecimal subtotal) {
    public Parcel {
        Objects.requireNonNull(weightKg, "weightKg");
        Objects.requireNonNull(subtotal, "subtotal");
        if (weightKg.signum() <= 0) {
            throw new IllegalArgumentException("weightKg must be positive: " + weightKg);
        }
        if (subtotal.signum() < 0) {
            throw new IllegalArgumentException("subtotal must not be negative: " + subtotal);
        }
    }
}
