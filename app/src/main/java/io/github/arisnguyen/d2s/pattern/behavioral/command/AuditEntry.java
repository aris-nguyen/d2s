package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable audit record of one invoker action.
 *
 * @param at          when it happened
 * @param action      what happened
 * @param description command description
 */
public record AuditEntry(Instant at, Action action, String description) {

    /** Kinds of audited actions. */
    public enum Action { EXECUTED, UNDONE, REDONE, FAILED }

    public AuditEntry {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(description, "description");
    }

    @Override
    public String toString() {
        return action + ": " + description;
    }
}
