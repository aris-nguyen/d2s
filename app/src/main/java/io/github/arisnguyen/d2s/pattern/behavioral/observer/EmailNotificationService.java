package io.github.arisnguyen.d2s.pattern.behavioral.observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Concrete observer that records the customer e-mail it would send for each event. */
public final class EmailNotificationService implements OrderObserver {
    private final List<String> sentEmails = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void onOrderEvent(OrderEvent event) {
        sentEmails.add("Email to " + event.customerEmail() + ": Order " + event.orderId()
                + " status is now " + event.status());
    }

    /** Snapshot of the e-mails recorded so far. */
    public List<String> sentEmails() {
        synchronized (sentEmails) {
            return List.copyOf(sentEmails);
        }
    }
}
