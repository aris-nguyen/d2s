package io.github.arisnguyen.d2s.pattern.behavioral.memento;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Client-facing facade tying an {@link Editor} to its {@link History}. The editor's initial state
 * is committed as version 1. Edits made since the last {@link #commit} are lost on undo/redo.
 */
public final class EditorSession {

    private final Editor editor;
    private final History history;

    public EditorSession(Editor editor, History history) {
        this.editor = Objects.requireNonNull(editor, "editor");
        this.history = Objects.requireNonNull(history, "history");
        history.commit(editor.snapshot("initial"));
    }

    public Editor editor() {
        return editor;
    }

    /** Saves a labelled version of the current state. */
    public Memento commit(String label) {
        Memento memento = editor.snapshot(label);
        history.commit(memento);
        return memento;
    }

    /** @return {@code true} if an older version was restored */
    public boolean undo() {
        return apply(history.undo());
    }

    /** @return {@code true} if a newer version was restored */
    public boolean redo() {
        return apply(history.redo());
    }

    /** @return immutable list of retained versions, oldest first */
    public List<Memento> versions() {
        return history.versions();
    }

    private boolean apply(Optional<Memento> target) {
        target.ifPresent(editor::restore);
        return target.isPresent();
    }
}
