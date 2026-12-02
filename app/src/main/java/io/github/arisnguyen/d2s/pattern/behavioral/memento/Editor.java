package io.github.arisnguyen.d2s.pattern.behavioral.memento;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Originator: a minimal text document with a title, body and cursor. Not thread-safe. */
public final class Editor {

    private final Clock clock;
    private String title = "";
    private String content = "";
    private int cursor;
    private int nextVersion = 1;

    public Editor() {
        this(Clock.systemUTC());
    }

    public Editor(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void setTitle(String title) {
        this.title = Objects.requireNonNull(title, "title");
    }

    /** Inserts text at the cursor and moves the cursor after it. */
    public void insert(String text) {
        Objects.requireNonNull(text, "text");
        content = content.substring(0, cursor) + text + content.substring(cursor);
        cursor += text.length();
    }

    public void moveCursor(int position) {
        if (position < 0 || position > content.length()) {
            throw new IllegalArgumentException("cursor out of range: " + position);
        }
        cursor = position;
    }

    public String title() {
        return title;
    }

    public String content() {
        return content;
    }

    public int cursor() {
        return cursor;
    }

    /** Captures the current state as a new version. */
    public Memento snapshot(String label) {
        return new State(nextVersion++, Objects.requireNonNull(label, "label"), clock.instant(),
                title, content, cursor);
    }

    /**
     * Restores a snapshot previously produced by an editor.
     *
     * @throws IllegalArgumentException if the memento was not created by an {@code Editor}
     */
    public void restore(Memento memento) {
        if (!(Objects.requireNonNull(memento, "memento") instanceof State state)) {
            throw new IllegalArgumentException("Foreign memento: " + memento);
        }
        title = state.title();
        content = state.content();
        cursor = state.cursor();
    }

    private record State(int version, String label, Instant savedAt,
                         String title, String content, int cursor) implements Memento { }
}
