package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.List;
import java.util.Objects;

/**
 * Immutable input of the order validation pipeline: who is ordering and what.
 *
 * @param orderId              business identifier of the order
 * @param bearerToken          raw Authorization header value, may be {@code null} for anonymous callers
 * @param role                 caller role
 * @param requestsInLastMinute number of requests the caller made in the last minute
 * @param lines                ordered lines (defensively copied)
 */
public record OrderRequest(String orderId, String bearerToken, Role role,
                           int requestsInLastMinute, List<OrderLine> lines) {

    /** Caller roles recognised by the pipeline. */
    public enum Role { GUEST, CUSTOMER, ADMIN }

    /**
     * One line of an order.
     *
     * @param sku      stock keeping unit
     * @param quantity requested units, positive
     */
    public record OrderLine(String sku, int quantity) {
        public OrderLine {
            Objects.requireNonNull(sku, "sku");
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive: " + quantity);
            }
        }
    }

    public OrderRequest {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(lines, "lines");
        if (requestsInLastMinute < 0) {
            throw new IllegalArgumentException("requestsInLastMinute must be >= 0");
        }
        lines = List.copyOf(lines);
    }
}
