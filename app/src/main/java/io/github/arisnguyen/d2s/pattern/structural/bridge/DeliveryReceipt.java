package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/**
 * Proof of what a channel sent.
 *
 * @param channel   channel name
 * @param recipient resolved recipient
 * @param payload   the exact text placed on the wire after channel-specific formatting
 */
public record DeliveryReceipt(String channel, String recipient, String payload) {

    public DeliveryReceipt {
        Objects.requireNonNull(channel, "channel must not be null");
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(payload, "payload must not be null");
    }
}
