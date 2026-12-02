package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.Objects;

/** Outcome of a validation step: either {@link Passed} or {@link Rejected}. */
public sealed interface ValidationResult {

    /** @return {@code true} when the request may proceed */
    default boolean isValid() {
        return this instanceof Passed;
    }

    /** All checks passed. */
    record Passed() implements ValidationResult { }

    /**
     * A check failed.
     *
     * @param code    stable machine-readable code (e.g. {@code AUTH_FAILED})
     * @param message human-readable explanation
     */
    record Rejected(String code, String message) implements ValidationResult {
        public Rejected {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(message, "message");
        }
    }

    static ValidationResult passed() {
        return new Passed();
    }

    static ValidationResult rejected(String code, String message) {
        return new Rejected(code, message);
    }
}
