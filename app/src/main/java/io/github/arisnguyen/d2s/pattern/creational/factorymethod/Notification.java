package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.Objects;

/**
 * A channel-agnostic message to deliver.
 *
 * @param recipient channel-specific address (email address, phone number or device token)
 * @param subject   short title; used by email and push, ignored by SMS
 * @param body      message text
 */
public record Notification(String recipient, String subject, String body) {

    public Notification {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(subject, "subject must not be null");
        Objects.requireNonNull(body, "body must not be null");
    }
}
