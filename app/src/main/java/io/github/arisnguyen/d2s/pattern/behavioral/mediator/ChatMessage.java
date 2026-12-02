package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable chat message as delivered to a participant.
 *
 * @param sender    name of the sender
 * @param recipient name of the sole recipient for a private message, {@code null} for a broadcast
 * @param text      message body, non-blank
 * @param sentAt    time the room accepted the message
 */
public record ChatMessage(String sender, String recipient, String text, Instant sentAt) {

    public ChatMessage {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(sentAt, "sentAt");
        if (text.isBlank()) {
            throw new IllegalArgumentException("text must not be blank");
        }
    }

    public boolean isPrivate() {
        return recipient != null;
    }

    public Optional<String> privateRecipient() {
        return Optional.ofNullable(recipient);
    }
}
