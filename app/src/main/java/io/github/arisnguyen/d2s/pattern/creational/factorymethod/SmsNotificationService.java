package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Concrete creator for SMS: requires an E.164 phone number and a body of at most 160 characters. */
public final class SmsNotificationService extends NotificationService {

    static final int MAX_LENGTH = 160;
    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    public SmsNotificationService(Consumer<String> log) {
        super(log);
    }

    @Override
    protected NotificationSender createSender() {
        return new SmsSender();
    }

    @Override
    protected void validate(Notification n) {
        require(E164.matcher(n.recipient()).matches(), "invalid phone number (E.164 expected): " + n.recipient());
        require(!n.body().isBlank(), "sms body must not be blank");
        require(n.body().length() <= MAX_LENGTH, "sms body exceeds " + MAX_LENGTH + " characters");
    }

    @Override
    public Channel channel() {
        return Channel.SMS;
    }
}
