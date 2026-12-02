package io.github.arisnguyen.d2s.pattern.structural.bridge;

/**
 * Implementor: how a rendered {@link Message} physically reaches a person (email, SMS, Slack...).
 *
 * <p><b>Problem solved (Bridge):</b> notification <i>kinds</i> (alert, digest...) and delivery
 * <i>channels</i> vary independently. Subclassing every combination gives N x M classes; a bridge
 * keeps N + M by letting {@link Notification} hold a channel by composition.
 *
 * <p><b>Participants:</b> {@code DeliveryChannel} (Implementor) with {@link EmailChannel},
 * {@link SmsChannel}, {@link SlackChannel} (Concrete Implementors); {@link Notification}
 * (Abstraction) with {@link AlertNotification} and {@link SummaryNotification} (Refined
 * Abstractions).
 *
 * <p><b>When not to use:</b> if only one dimension varies, plain inheritance or a strategy is
 * simpler. Do not bridge dimensions that always change together.
 */
public interface DeliveryChannel {

    /** Short channel identifier, e.g. {@code "email"}. */
    String name();

    /**
     * Adapts the message to the channel's constraints and hands it to the transport.
     *
     * @param message the channel-agnostic message, never {@code null}
     * @return a receipt describing exactly what was put on the wire
     */
    DeliveryReceipt deliver(Message message);
}
