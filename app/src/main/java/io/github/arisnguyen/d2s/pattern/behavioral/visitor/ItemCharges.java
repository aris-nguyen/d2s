package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Tax and shipping owed for one or more cart lines.
 *
 * @param tax      tax amount, not negative
 * @param shipping shipping amount, not negative
 */
public record ItemCharges(BigDecimal tax, BigDecimal shipping) {
    public static final ItemCharges ZERO = new ItemCharges(BigDecimal.ZERO, BigDecimal.ZERO);

    public ItemCharges {
        Objects.requireNonNull(tax, "tax");
        Objects.requireNonNull(shipping, "shipping");
    }

    public ItemCharges plus(ItemCharges other) {
        Objects.requireNonNull(other, "other");
        return new ItemCharges(tax.add(other.tax), shipping.add(other.shipping));
    }

    /** Tax plus shipping. */
    public BigDecimal total() {
        return tax.add(shipping);
    }
}
