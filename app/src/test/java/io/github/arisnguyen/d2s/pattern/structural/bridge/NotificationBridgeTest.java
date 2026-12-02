package io.github.arisnguyen.d2s.pattern.structural.bridge;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Bridge Pattern - Notification x Delivery Channel")
class NotificationBridgeTest {

    @Nested
    @DisplayName("Alert notifications")
    class Alerts {
        @Test
        @DisplayName("email keeps subject with severity and body")
        void email() {
            var receipt = new AlertNotification(new EmailChannel(), AlertNotification.Severity.WARNING, "Disk 90%")
                    .send("ops@example.com");

            assertEquals("email", receipt.channel());
            assertEquals("Subject: [WARNING] Alert\n\nDisk 90%", receipt.payload());
        }

        @Test
        @DisplayName("SMS truncates to 160 characters")
        void smsTruncates() {
            var receipt = new AlertNotification(new SmsChannel(), AlertNotification.Severity.CRITICAL, "x".repeat(500))
                    .send("+15551234567");

            assertEquals(SmsChannel.MAX_LENGTH, receipt.payload().length());
            assertTrue(receipt.payload().endsWith("..."));
        }

        @Test
        @DisplayName("Slack renders bold headline")
        void slack() {
            var receipt = new AlertNotification(new SlackChannel(), AlertNotification.Severity.INFO, "Deployed")
                    .send("#ops");

            assertEquals("*[INFO] Alert*\nDeployed", receipt.payload());
        }
    }

    @Nested
    @DisplayName("Summary notifications")
    class Summaries {
        @Test
        @DisplayName("renders bullet list over any channel")
        void bullets() {
            var receipt = new SummaryNotification(new EmailChannel(), "Digest", List.of("a", "b"))
                    .send("dev@example.com");

            assertEquals("Subject: Digest (2 items)\n\n- a\n- b", receipt.payload());
        }

        @Test
        @DisplayName("handles an empty list")
        void empty() {
            var receipt = new SummaryNotification(new SlackChannel(), "Digest", List.of()).send("@bob");
            assertTrue(receipt.payload().contains("Nothing to report."));
        }

        @Test
        @DisplayName("defensively copies the items")
        void defensiveCopy() {
            var items = new ArrayList<>(List.of("a"));
            var summary = new SummaryNotification(new EmailChannel(), "D", items);
            items.add("b");

            assertTrue(summary.send("x@y.z").payload().endsWith("- a"));
        }
    }

    @Nested
    @DisplayName("Independence of the two hierarchies")
    class Independence {
        @Test
        @DisplayName("a custom channel plugs in without touching notifications")
        void customChannel() {
            var sent = new ArrayList<Message>();
            DeliveryChannel recording = new DeliveryChannel() {
                public String name() { return "test"; }
                public DeliveryReceipt deliver(Message m) {
                    sent.add(m);
                    return new DeliveryReceipt(name(), m.recipient(), m.body());
                }
            };

            new AlertNotification(recording, AlertNotification.Severity.INFO, "hi").send("anyone");

            assertEquals(1, sent.size());
            assertEquals("anyone", sent.get(0).recipient());
        }
    }

    @Nested
    @DisplayName("Validation")
    class Validation {
        @Test
        @DisplayName("channels reject malformed recipients")
        void badRecipients() {
            var alert = AlertNotification.Severity.INFO;
            assertThrows(IllegalArgumentException.class, () -> new AlertNotification(new EmailChannel(), alert, "m").send("nope"));
            assertThrows(IllegalArgumentException.class, () -> new AlertNotification(new SmsChannel(), alert, "m").send("abc"));
            assertThrows(IllegalArgumentException.class, () -> new AlertNotification(new SlackChannel(), alert, "m").send("ops"));
            assertThrows(IllegalArgumentException.class, () -> new Message(" ", "s", "b"));
        }

        @Test
        @DisplayName("null collaborators are rejected")
        void nulls() {
            assertThrows(NullPointerException.class,
                    () -> new AlertNotification(null, AlertNotification.Severity.INFO, "m"));
            assertThrows(NullPointerException.class, () -> new AlertNotification(new EmailChannel(), null, "m"));
            assertThrows(NullPointerException.class, () -> new SummaryNotification(new EmailChannel(), "t", null));
        }
    }
}
