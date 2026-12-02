package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.concurrent.atomic.AtomicLong;

/** Concrete product: delivers notifications to a mobile push service (simulated). */
public final class PushSender implements NotificationSender {

    private final AtomicLong sequence = new AtomicLong();

    @Override
    public DeliveryReceipt deliver(Notification notification) {
        return new DeliveryReceipt(Channel.PUSH, "push-" + sequence.incrementAndGet(), notification.recipient());
    }
}
