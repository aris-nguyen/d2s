package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.Objects;

/**
 * Domain object produced by the import pipeline.
 *
 * @param name  display name, not blank
 * @param email normalised (lower-case) e-mail address
 */
public record Contact(String name, String email) {
    public Contact {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
    }
}
