package io.github.arisnguyen.d2s.pattern.structural.adapter;

import java.util.Objects;

/**
 * Modern, immutable payment outcome.
 *
 * @param transactionId provider transaction id, empty when none was issued
 * @param status        normalised outcome
 * @param message       human readable detail from the provider
 */
public record PaymentResponse(String transactionId, Status status, String message) {

    /** Provider-independent outcome. */
    public enum Status { SUCCESS, DECLINED }

    public PaymentResponse {
        Objects.requireNonNull(transactionId, "transactionId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }
}
