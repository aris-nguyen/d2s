package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.concurrent.atomic.AtomicLong;

/** Concrete product: delivers notifications through an SMS gateway (simulated). */
public final class SmsSender implements NotificationSender {

    private final AtomicLong sequence = new AtomicLong();

    @Override
    public DeliveryReceipt deliver(Notification notification) {
        return new DeliveryReceipt(Channel.SMS, "sms-" + sequence.incrementAndGet(), notification.recipient());
    }
}
