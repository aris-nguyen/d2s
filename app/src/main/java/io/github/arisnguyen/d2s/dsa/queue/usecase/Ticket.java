package io.github.arisnguyen.d2s.dsa.queue.usecase;

import java.util.Objects;

/**
 * A customer support request waiting for an agent. Immutable value object.
 *
 * @param id       arrival sequence number assigned by the dispatcher, at least 1
 * @param customer who raised the ticket
 * @param subject  one-line summary
 */
public record Ticket(long id, String customer, String subject) {

    public Ticket {
        Objects.requireNonNull(customer, "customer must not be null");
        Objects.requireNonNull(subject, "subject must not be null");
        if (id < 1) {
            throw new IllegalArgumentException("id must be at least 1: " + id);
        }
        if (customer.isBlank()) {
            throw new IllegalArgumentException("customer must not be blank");
        }
        if (subject.isBlank()) {
            throw new IllegalArgumentException("subject must not be blank");
        }
    }
}
