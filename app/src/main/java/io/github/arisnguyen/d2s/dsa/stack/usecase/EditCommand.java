package io.github.arisnguyen.d2s.dsa.stack.usecase;

/** A reversible edit (the Command pattern) that can be pushed on an undo stack. */
public interface EditCommand {

    /** Applies the edit. */
    void execute();

    /** Reverts exactly what {@link #execute()} did. */
    void undo();

    /** Short human-readable label, e.g. for an "Undo Typing" menu item. */
    String description();
}
