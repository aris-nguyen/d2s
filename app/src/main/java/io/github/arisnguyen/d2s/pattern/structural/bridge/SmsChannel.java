package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/** Concrete Implementor: SMS has no subject line and a hard 160 character limit. */
public final class SmsChannel implements DeliveryChannel {

    /** Maximum length of one GSM-7 text message. */
    public static final int MAX_LENGTH = 160;

    @Override
    public String name() {
        return "sms";
    }

    @Override
    public DeliveryReceipt deliver(Message message) {
        Objects.requireNonNull(message, "message must not be null");
        if (!message.recipient().matches("\\+?[0-9]{6,15}")) {
            throw new IllegalArgumentException("Not a phone number: " + message.recipient());
        }
        String text = message.subject() + ": " + message.body();
        if (text.length() > MAX_LENGTH) {
            text = text.substring(0, MAX_LENGTH - 3) + "...";
        }
        return new DeliveryReceipt(name(), message.recipient(), text);
    }
}
