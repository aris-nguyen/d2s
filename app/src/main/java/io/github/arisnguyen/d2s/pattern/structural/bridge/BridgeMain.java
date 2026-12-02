package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.List;

/** Demo: any notification type works over any channel, with no combined subclasses. */
public class BridgeMain {
    public static void main(String[] args) {
        Notification alert = new AlertNotification(new SmsChannel(),
                AlertNotification.Severity.CRITICAL, "Database primary is down");
        Notification digest = new SummaryNotification(new SlackChannel(), "Nightly build",
                List.of("42 tests passed", "1 flaky test retried"));

        System.out.println(alert.send("+15551234567"));
        System.out.println(digest.send("#ci"));
    }
}
