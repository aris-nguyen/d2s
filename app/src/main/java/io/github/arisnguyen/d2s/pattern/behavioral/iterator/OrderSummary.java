package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * One row of a customer's order history.
 *
 * @param id       order identifier
 * @param placedAt when the order was placed
 * @param total    order total, non-negative
 */
public record OrderSummary(String id, Instant placedAt, BigDecimal total) {

    public OrderSummary {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(placedAt, "placedAt");
        Objects.requireNonNull(total, "total");
        if (total.signum() < 0) {
            throw new IllegalArgumentException("total must not be negative");
        }
    }
}
