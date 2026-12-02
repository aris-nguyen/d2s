package io.github.arisnguyen.d2s.dsa.stack.usecase;

import java.util.Objects;

/** Inserts text at a position; undo removes exactly that text. */
public final class InsertText implements EditCommand {

    private final TextDocument document;
    private final int position;
    private final String value;

    public InsertText(TextDocument document, int position, String value) {
        this.document = Objects.requireNonNull(document, "document must not be null");
        this.value = Objects.requireNonNull(value, "value must not be null");
        if (value.isEmpty()) {
            throw new IllegalArgumentException("value must not be empty");
        }
        this.position = position;
    }

    @Override
    public void execute() {
        document.insert(position, value);
    }

    @Override
    public void undo() {
        document.delete(position, value.length());
    }

    @Override
    public String description() {
        return "Insert \"" + value + "\"";
    }
}
