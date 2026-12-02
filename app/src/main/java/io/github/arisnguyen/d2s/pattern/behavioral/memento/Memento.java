package io.github.arisnguyen.d2s.pattern.behavioral.memento;

import java.time.Instant;

/**
 * Opaque, immutable snapshot of an {@link Editor}'s state.
 *
 * <p><b>Problem:</b> a document editor needs undo/redo and a version list, but exposing its
 * internals (or letting callers fabricate states) would break encapsulation.
 *
 * <p><b>Participants:</b> originator ({@link Editor}) creates and restores mementos; the memento
 * (this interface) exposes only metadata, its state lives in a private record inside the editor;
 * caretaker ({@link History}, {@link EditorSession}) stores mementos without reading their state.
 *
 * <p><b>Do not use</b> when state is huge and snapshots are frequent (store deltas / commands
 * instead) or when the state is already an immutable value you can simply keep.
 */
public interface Memento {

    /** @return monotonically increasing version number assigned by the originator */
    int version();

    /** @return human-readable label such as "after intro" */
    String label();

    /** @return when the snapshot was taken */
    Instant savedAt();
}
