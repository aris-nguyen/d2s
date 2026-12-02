package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.concurrent.atomic.AtomicLong;

/** Concrete product: delivers notifications over SMTP (simulated). */
public final class EmailSender implements NotificationSender {

    private final AtomicLong sequence = new AtomicLong();

    @Override
    public DeliveryReceipt deliver(Notification notification) {
        return new DeliveryReceipt(Channel.EMAIL, "email-" + sequence.incrementAndGet(), notification.recipient());
    }
}
