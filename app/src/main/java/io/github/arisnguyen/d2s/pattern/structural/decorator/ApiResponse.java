package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.util.Objects;

/**
 * Immutable HTTP-like response.
 *
 * @param status HTTP status code (100..599)
 * @param body   response body
 */
public record ApiResponse(int status, String body) {

    public ApiResponse {
        if (status < 100 || status > 599) {
            throw new IllegalArgumentException("status out of range: " + status);
        }
        Objects.requireNonNull(body, "body must not be null");
    }

    public boolean isServerError() {
        return status >= 500;
    }
}
