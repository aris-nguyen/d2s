package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/** Concrete Implementor: Slack renders a bold headline and requires a {@code #channel} or {@code @user} target. */
public final class SlackChannel implements DeliveryChannel {

    @Override
    public String name() {
        return "slack";
    }

    @Override
    public DeliveryReceipt deliver(Message message) {
        Objects.requireNonNull(message, "message must not be null");
        String target = message.recipient();
        if (!target.startsWith("#") && !target.startsWith("@")) {
            throw new IllegalArgumentException("Slack target must start with # or @: " + target);
        }
        return new DeliveryReceipt(name(), target, "*" + message.subject() + "*\n" + message.body());
    }
}
