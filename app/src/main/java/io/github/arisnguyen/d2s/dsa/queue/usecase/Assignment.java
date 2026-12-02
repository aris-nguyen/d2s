package io.github.arisnguyen.d2s.dsa.queue.usecase;

import java.util.Objects;

/**
 * Result of handing a ticket to an agent.
 *
 * @param ticket the ticket that left the queue
 * @param agent  who will work on it
 */
public record Assignment(Ticket ticket, String agent) {

    public Assignment {
        Objects.requireNonNull(ticket, "ticket must not be null");
        Objects.requireNonNull(agent, "agent must not be null");
        if (agent.isBlank()) {
            throw new IllegalArgumentException("agent must not be blank");
        }
    }
}
