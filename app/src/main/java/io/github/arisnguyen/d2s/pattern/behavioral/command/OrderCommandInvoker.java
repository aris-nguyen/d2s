package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import io.github.arisnguyen.d2s.pattern.behavioral.command.AuditEntry.Action;

/**
 * Invoker: runs commands and supports undo, redo and an immutable audit trail.
 * Executing a new command discards the redo history. Not thread-safe.
 */
public final class OrderCommandInvoker {

    private final Clock clock;
    private final Deque<OrderCommand> undoStack = new ArrayDeque<>();
    private final Deque<OrderCommand> redoStack = new ArrayDeque<>();
    private final List<AuditEntry> audit = new ArrayList<>();

    public OrderCommandInvoker() {
        this(Clock.systemUTC());
    }

    public OrderCommandInvoker(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Executes and records the command; a failure is audited, rethrown and leaves the stacks intact. */
    public void execute(OrderCommand command) {
        Objects.requireNonNull(command, "command");
        run(command, Action.EXECUTED);
        undoStack.push(command);
        redoStack.clear();
    }

    /** @return {@code true} if a command was undone, {@code false} if there was nothing to undo */
    public boolean undo() {
        OrderCommand command = undoStack.peek();
        if (command == null) {
            return false;
        }
        try {
            command.undo();
        } catch (RuntimeException e) {
            record(Action.FAILED, "undo " + command.description());
            throw e;
        }
        undoStack.pop();
        redoStack.push(command);
        record(Action.UNDONE, command.description());
        return true;
    }

    /** @return {@code true} if a command was re-executed, {@code false} if there was nothing to redo */
    public boolean redo() {
        OrderCommand command = redoStack.peek();
        if (command == null) {
            return false;
        }
        run(command, Action.REDONE);
        redoStack.pop();
        undoStack.push(command);
        return true;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** @return unmodifiable snapshot of the audit trail, oldest first */
    public List<AuditEntry> auditLog() {
        return List.copyOf(audit);
    }

    private void run(OrderCommand command, Action action) {
        try {
            command.execute();
        } catch (RuntimeException e) {
            record(Action.FAILED, command.description());
            throw e;
        }
        record(action, command.description());
    }

    private void record(Action action, String description) {
        audit.add(new AuditEntry(clock.instant(), action, description));
    }
}
