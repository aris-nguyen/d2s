package io.github.arisnguyen.d2s.pattern.structural.bridge;

import java.util.List;
import java.util.Objects;

/** Refined Abstraction: a digest that renders a list of items as a bulleted body. */
public final class SummaryNotification extends Notification {

    private final String title;
    private final List<String> items;

    public SummaryNotification(DeliveryChannel channel, String title, List<String> items) {
        super(channel);
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.items = List.copyOf(Objects.requireNonNull(items, "items must not be null"));
    }

    @Override
    protected Message compose(String recipient) {
        String body = items.isEmpty() ? "Nothing to report."
                : String.join("\n", items.stream().map(item -> "- " + item).toList());
        return new Message(recipient, title + " (" + items.size() + " items)", body);
    }
}
