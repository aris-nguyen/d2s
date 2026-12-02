package io.github.arisnguyen.d2s.pattern.behavioral.command;

/**
 * A reversible shopping-cart action.
 *
 * <p><b>Problem:</b> the UI needs undo/redo and an audit trail of cart actions without knowing how
 * each action mutates cart and stock.
 *
 * <p><b>Participants:</b> command (this interface), {@link AddItemCommand} and
 * {@link CancelItemCommand} (concrete commands), {@link CartService} (receiver),
 * {@link OrderCommandInvoker} (invoker with undo/redo stacks and audit log).
 *
 * <p><b>Do not use</b> for fire-and-forget calls that are never undone, queued or logged; a plain
 * method call or lambda is enough there.
 *
 * <p>Contract: {@link #undo()} reverses the effect of the last {@link #execute()}, and
 * {@code execute()} may be called again afterwards (redo).
 */
public interface OrderCommand {

    void execute();

    void undo();

    /** @return short human-readable description used in the audit log */
    String description();
}
