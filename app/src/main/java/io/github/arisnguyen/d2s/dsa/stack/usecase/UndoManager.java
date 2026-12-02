package io.github.arisnguyen.d2s.dsa.stack.usecase;

import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.stack.ArrayBasedStack;
import io.github.arisnguyen.d2s.dsa.stack.StackADT;

/**
 * Editor undo/redo built on two {@link ArrayBasedStack}s.
 *
 * <p>
 * <b>Why stacks:</b> undo must reverse the most recent edit first, which is
 * exactly LIFO. Undone edits move to a second stack so redo can replay them in
 * the opposite order; running a brand new edit invalidates that redo branch.
 *
 * <p>
 * <b>Complexity:</b> {@code run}, {@code undo}, {@code redo}: O(1) stack work
 * plus the cost of the command itself ({@code run} clears the redo stack in
 * O(r) for r undone edits).
 */
public final class UndoManager {

    private final StackADT<EditCommand> undoStack = new ArrayBasedStack<>();
    private final StackADT<EditCommand> redoStack = new ArrayBasedStack<>();

    /**
     * Executes a command and records it. If the command throws, nothing is
     * recorded and the redo history is preserved.
     */
    public void run(EditCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    /**
     * Reverts the most recent edit.
     *
     * @throws IllegalStateException if there is nothing to undo
     */
    public void undo() {
        if (!canUndo()) {
            throw new IllegalStateException("Nothing to undo");
        }
        EditCommand command = undoStack.top();
        command.undo();
        undoStack.pop();
        redoStack.push(command);
    }

    /**
     * Re-applies the most recently undone edit.
     *
     * @throws IllegalStateException if there is nothing to redo
     */
    public void redo() {
        if (!canRedo()) {
            throw new IllegalStateException("Nothing to redo");
        }
        EditCommand command = redoStack.top();
        command.execute();
        redoStack.pop();
        undoStack.push(command);
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /** Label of the edit {@link #undo()} would revert, e.g. for a menu item. */
    public String nextUndoDescription() {
        if (!canUndo()) {
            throw new IllegalStateException("Nothing to undo");
        }
        return undoStack.top().description();
    }

    public int undoDepth() {
        return undoStack.size();
    }

    public int redoDepth() {
        return redoStack.size();
    }
}
