package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.Objects;

/**
 * Abstraction: a kind of notification that decides <i>what</i> to say, and delegates <i>how</i> it
 * is delivered to a {@link DeliveryChannel}.
 *
 * <p>The channel is injected through the constructor and is fixed for the notification's lifetime,
 * so instances are effectively immutable. See {@link DeliveryChannel} for the full pattern
 * description.
 */
public abstract sealed class Notification permits AlertNotification, SummaryNotification {

    private final DeliveryChannel channel;

    protected Notification(DeliveryChannel channel) {
        this.channel = Objects.requireNonNull(channel, "channel must not be null");
    }

    /** Builds the channel-agnostic content for the given recipient. */
    protected abstract Message compose(String recipient);

    /**
     * Composes and delivers this notification.
     *
     * @param recipient address valid for the configured channel
     * @return the delivery receipt
     */
    public final DeliveryReceipt send(String recipient) {
        return channel.deliver(compose(recipient));
    }
}
