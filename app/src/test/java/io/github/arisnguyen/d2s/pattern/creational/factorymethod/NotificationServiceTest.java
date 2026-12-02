package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Factory Method pattern: notification channels")
class NotificationServiceTest {

    private final List<String> log = new ArrayList<>();

    @Nested
    @DisplayName("each creator produces its own sender")
    class Creation {

        @Test
        @DisplayName("email, sms and push receipts carry the right channel")
        void channels() {
            var email = new EmailNotificationService(log::add)
                    .send(new Notification("a@b.io", "Hi", "Body"));
            var sms = new SmsNotificationService(log::add)
                    .send(new Notification("+14155550123", "", "Body"));
            var push = new PushNotificationService(log::add)
                    .send(new Notification("tok", "Hi", "Body"));

            assertEquals(Channel.EMAIL, email.channel());
            assertEquals(Channel.SMS, sms.channel());
            assertEquals(Channel.PUSH, push.channel());
        }

        @Test
        @DisplayName("client code can use any creator polymorphically")
        void polymorphic() {
            NotificationService service = new PushNotificationService(log::add);
            assertEquals(Channel.PUSH, service.channel());
            assertEquals("tok", service.send(new Notification("tok", "T", "B")).recipient());
        }

        @Test
        @DisplayName("sender product is a sealed type with one implementation per channel")
        void sealedProducts() {
            assertEquals(3, NotificationSender.class.getPermittedSubclasses().length);
        }
    }

    @Nested
    @DisplayName("template method workflow")
    class Workflow {

        @Test
        @DisplayName("logs sending and delivery in order")
        void logsInOrder() {
            new EmailNotificationService(log::add).send(new Notification("a@b.io", "Hi", "Body"));
            assertEquals(2, log.size());
            assertTrue(log.get(0).contains("sending to a@b.io"));
            assertTrue(log.get(1).contains("delivered email-1"));
        }

        @Test
        @DisplayName("invalid notification is logged, rejected and never delivered")
        void rejects() {
            var service = new EmailNotificationService(log::add);
            assertThrows(InvalidNotificationException.class,
                    () -> service.send(new Notification("not-an-email", "Hi", "Body")));
            assertEquals(1, log.size());
            assertTrue(log.get(0).contains("rejected"));
        }

        @Test
        @DisplayName("null notification and null log are rejected")
        void nulls() {
            assertThrows(NullPointerException.class,
                    () -> new EmailNotificationService(log::add).send(null));
            assertThrows(NullPointerException.class, () -> new EmailNotificationService(null));
            assertThrows(NullPointerException.class, () -> new Notification(null, "s", "b"));
        }
    }

    @Nested
    @DisplayName("channel-specific validation")
    class Validation {

        @Test
        @DisplayName("email requires address and subject")
        void email() {
            var s = new EmailNotificationService(log::add);
            assertThrows(InvalidNotificationException.class, () -> s.send(new Notification("a@b", "Hi", "B")));
            assertThrows(InvalidNotificationException.class, () -> s.send(new Notification("a@b.io", " ", "B")));
        }

        @Test
        @DisplayName("sms requires E.164 number and a body within 160 chars")
        void sms() {
            var s = new SmsNotificationService(log::add);
            assertThrows(InvalidNotificationException.class, () -> s.send(new Notification("0123", "", "B")));
            assertThrows(InvalidNotificationException.class,
                    () -> s.send(new Notification("+14155550123", "", "x".repeat(161))));
            assertEquals("sms-1", s.send(new Notification("+14155550123", "", "x".repeat(160))).messageId());
        }

        @Test
        @DisplayName("push requires token and a short title")
        void push() {
            var s = new PushNotificationService(log::add);
            assertThrows(InvalidNotificationException.class, () -> s.send(new Notification(" ", "T", "B")));
            assertThrows(InvalidNotificationException.class,
                    () -> s.send(new Notification("tok", "t".repeat(66), "B")));
        }
    }
}
