package io.github.arisnguyen.d2s.dsa.stack.usecase;

import java.util.Objects;

/** Minimal mutable text buffer that an editor operates on. */
public final class TextDocument {

    private final StringBuilder text = new StringBuilder();

    /** Current contents. */
    public String text() {
        return text.toString();
    }

    public int length() {
        return text.length();
    }

    /**
     * Inserts {@code value} at {@code position}.
     *
     * @throws IllegalArgumentException if the position is outside 0..length
     */
    public void insert(int position, String value) {
        Objects.requireNonNull(value, "value must not be null");
        if (position < 0 || position > text.length()) {
            throw new IllegalArgumentException("position out of range: " + position + " (length " + text.length() + ")");
        }
        text.insert(position, value);
    }

    /**
     * Deletes {@code length} characters starting at {@code position}.
     *
     * @return the removed text
     * @throws IllegalArgumentException if the range is not inside the document
     */
    public String delete(int position, int length) {
        if (position < 0 || length < 0 || position + length > text.length()) {
            throw new IllegalArgumentException(
                    "range out of bounds: position " + position + ", length " + length + " (document length " + text.length() + ")");
        }
        String removed = text.substring(position, position + length);
        text.delete(position, position + length);
        return removed;
    }

    @Override
    public String toString() {
        return text.toString();
    }
}
