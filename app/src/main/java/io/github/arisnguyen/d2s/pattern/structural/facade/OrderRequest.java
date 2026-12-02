package io.github.arisnguyen.d2s.pattern.structural.facade;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Everything the facade needs to check an order out.
 *
 * @param orderId    unique, non-blank order id
 * @param customerId customer to charge
 * @param address    delivery address
 * @param lines      at least one line
 * @param total      amount to charge, strictly positive
 */
public record OrderRequest(String orderId, String customerId, String address, List<Line> lines, BigDecimal total) {

    /** One product line. */
    public record Line(String sku, int quantity) {
        public Line {
            if (sku == null || sku.isBlank()) {
                throw new IllegalArgumentException("sku must not be null or blank");
            }
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive but was " + quantity);
            }
        }
    }

    public OrderRequest {
        requireText(orderId, "orderId");
        requireText(customerId, "customerId");
        requireText(address, "address");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines must not be null"));
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one line");
        }
        Objects.requireNonNull(total, "total must not be null");
        if (total.signum() <= 0) {
            throw new IllegalArgumentException("total must be positive but was " + total);
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be null or blank");
        }
    }
}
