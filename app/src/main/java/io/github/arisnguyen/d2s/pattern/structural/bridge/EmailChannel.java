package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/** Concrete Implementor: email keeps subject and full body. */
public final class EmailChannel implements DeliveryChannel {

    @Override
    public String name() {
        return "email";
    }

    @Override
    public DeliveryReceipt deliver(Message message) {
        Objects.requireNonNull(message, "message must not be null");
        if (!message.recipient().contains("@")) {
            throw new IllegalArgumentException("Not an email address: " + message.recipient());
        }
        return new DeliveryReceipt(name(), message.recipient(),
                "Subject: " + message.subject() + "\n\n" + message.body());
    }
}
