package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/** Refined Abstraction: an incident alert whose subject carries its severity. */
public final class AlertNotification extends Notification {

    /** Urgency of an alert. */
    public enum Severity { INFO, WARNING, CRITICAL }

    private final Severity severity;
    private final String description;

    public AlertNotification(DeliveryChannel channel, Severity severity, String description) {
        super(channel);
        this.severity = Objects.requireNonNull(severity, "severity must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
    }

    @Override
    protected Message compose(String recipient) {
        return new Message(recipient, "[" + severity + "] Alert", description);
    }
}
