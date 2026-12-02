package io.github.arisnguyen.d2s.dsa.stack.usecase;

import java.util.Objects;

/** Deletes a range; remembers the removed text so undo can restore it. */
public final class DeleteText implements EditCommand {

    private final TextDocument document;
    private final int position;
    private final int length;
    private String removed;

    public DeleteText(TextDocument document, int position, int length) {
        this.document = Objects.requireNonNull(document, "document must not be null");
        if (length < 1) {
            throw new IllegalArgumentException("length must be at least 1: " + length);
        }
        this.position = position;
        this.length = length;
    }

    @Override
    public void execute() {
        removed = document.delete(position, length);
    }

    @Override
    public void undo() {
        if (removed == null) {
            throw new IllegalStateException("Cannot undo a delete that was never executed");
        }
        document.insert(position, removed);
    }

    @Override
    public String description() {
        return "Delete " + length + " character(s)";
    }
}
