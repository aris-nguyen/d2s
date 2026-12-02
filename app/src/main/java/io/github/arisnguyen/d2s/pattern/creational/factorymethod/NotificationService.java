package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Creator: sends notifications through a channel chosen by the subclass.
 *
 * <p><b>Problem solved:</b> every channel needs the same workflow (validate, log, deliver, log) but
 * a different delivery object and different validation rules. The public {@link #send} method is a
 * template method that owns the workflow; subclasses supply the varying parts through the
 * {@link #createSender()} factory method and the {@link #validate(Notification)} hook. Callers
 * depend only on {@code NotificationService}, never on a concrete sender.
 *
 * <p><b>Participants:</b> {@code NotificationService} (creator); {@link EmailNotificationService},
 * {@link SmsNotificationService}, {@link PushNotificationService} (concrete creators);
 * {@link NotificationSender} and its implementations (products).
 *
 * <p><b>When not to use:</b> if the product is chosen from a runtime value and there is no shared
 * workflow, a plain {@code Map<Channel, Supplier<...>>} or static factory is simpler than a
 * parallel hierarchy of creators.
 */
public abstract class NotificationService {

    private final Consumer<String> log;

    /**
     * @param log sink for audit messages (inject {@code System.out::println}, a logger adapter, or a list in tests)
     */
    protected NotificationService(Consumer<String> log) {
        this.log = Objects.requireNonNull(log, "log must not be null");
    }

    /** Factory method: creates the channel-specific sender. */
    protected abstract NotificationSender createSender();

    /** Hook: throws {@link InvalidNotificationException} if the notification is unsuitable for this channel. */
    protected abstract void validate(Notification notification);

    /** Channel served by this service. */
    public abstract Channel channel();

    /**
     * Template method: validates, logs and delivers.
     *
     * @throws InvalidNotificationException if validation fails; nothing is sent in that case
     */
    public final DeliveryReceipt send(Notification notification) {
        Objects.requireNonNull(notification, "notification must not be null");
        try {
            validate(notification);
        } catch (InvalidNotificationException e) {
            log.accept("[" + channel() + "] rejected: " + e.getMessage());
            throw e;
        }
        log.accept("[" + channel() + "] sending to " + notification.recipient());
        DeliveryReceipt receipt = createSender().deliver(notification);
        log.accept("[" + channel() + "] delivered " + receipt.messageId());
        return receipt;
    }

    /** Shared validation helper for subclasses. */
    protected static void require(boolean condition, String message) {
        if (!condition) {
            throw new InvalidNotificationException(message);
        }
    }
}
