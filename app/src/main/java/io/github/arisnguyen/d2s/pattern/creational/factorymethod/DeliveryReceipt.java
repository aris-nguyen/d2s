package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.Objects;

/**
 * Proof that a channel accepted a notification.
 *
 * @param channel   channel used
 * @param messageId provider-assigned identifier
 * @param recipient address the message was sent to
 */
public record DeliveryReceipt(Channel channel, String messageId, String recipient) {

    public DeliveryReceipt {
        Objects.requireNonNull(channel, "channel must not be null");
        Objects.requireNonNull(messageId, "messageId must not be null");
        Objects.requireNonNull(recipient, "recipient must not be null");
    }
}
