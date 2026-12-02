package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Concrete creator for email: requires a plausible address and a non-blank subject. */
public final class EmailNotificationService extends NotificationService {

    private static final Pattern ADDRESS = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public EmailNotificationService(Consumer<String> log) {
        super(log);
    }

    @Override
    protected NotificationSender createSender() {
        return new EmailSender();
    }

    @Override
    protected void validate(Notification n) {
        require(ADDRESS.matcher(n.recipient()).matches(), "invalid email address: " + n.recipient());
        require(!n.subject().isBlank(), "email subject must not be blank");
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }
}
