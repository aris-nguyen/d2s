package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.Objects;

/** Thrown by {@link OrderValidationPipeline#validateOrThrow} when a request is rejected. */
public class ValidationException extends RuntimeException {

    private final String code;

    public ValidationException(String code, String message) {
        super(message);
        this.code = Objects.requireNonNull(code, "code");
    }

    /** @return stable machine-readable rejection code */
    public String code() {
        return code;
    }
}
