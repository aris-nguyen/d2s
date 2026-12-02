package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

/**
 * Product of the factory method: a channel-specific delivery mechanism.
 *
 * <p>Sealed so the set of channels is closed and exhaustively checkable; new channels are added by
 * extending this list together with a new {@link NotificationService} subclass.
 */
public sealed interface NotificationSender permits EmailSender, SmsSender, PushSender {

    /** Delivers the (already validated) notification and returns a receipt. */
    DeliveryReceipt deliver(Notification notification);
}
