package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.function.Consumer;

/** Concrete creator for push: requires a device token and a short title. */
public final class PushNotificationService extends NotificationService {

    static final int MAX_TITLE = 65;

    public PushNotificationService(Consumer<String> log) {
        super(log);
    }

    @Override
    protected NotificationSender createSender() {
        return new PushSender();
    }

    @Override
    protected void validate(Notification n) {
        require(!n.recipient().isBlank(), "device token must not be blank");
        require(!n.subject().isBlank(), "push title must not be blank");
        require(n.subject().length() <= MAX_TITLE, "push title exceeds " + MAX_TITLE + " characters");
    }

    @Override
    public Channel channel() {
        return Channel.PUSH;
    }
}
