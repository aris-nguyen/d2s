package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/**
 * Channel-agnostic content produced by a {@link Notification}.
 *
 * @param recipient address understood by the channel (email, phone number, Slack handle)
 * @param subject   short headline
 * @param body      full text
 */
public record Message(String recipient, String subject, String body) {

    public Message {
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(subject, "subject must not be null");
        Objects.requireNonNull(body, "body must not be null");
        if (recipient.isBlank()) {
            throw new IllegalArgumentException("recipient must not be blank");
        }
    }
}
