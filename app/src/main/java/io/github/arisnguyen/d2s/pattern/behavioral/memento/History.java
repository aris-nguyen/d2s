package io.github.arisnguyen.d2s.pattern.behavioral.memento;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Caretaker: bounded linear version history with undo/redo navigation. Committing after an undo
 * discards the redo branch; when the capacity is exceeded the oldest version is evicted.
 * Not thread-safe.
 */
public final class History {

    private final int capacity;
    private final List<Memento> versions = new ArrayList<>();
    private int current = -1;

    /** @param capacity maximum number of retained versions, at least 1 */
    public History(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1: " + capacity);
        }
        this.capacity = capacity;
    }

    /** Appends a new version after the current one. */
    public void commit(Memento memento) {
        Objects.requireNonNull(memento, "memento");
        versions.subList(current + 1, versions.size()).clear();
        versions.add(memento);
        if (versions.size() > capacity) {
            versions.remove(0);
        }
        current = versions.size() - 1;
    }

    /** Moves back one version. @return the version to restore, or empty if already at the oldest */
    public Optional<Memento> undo() {
        if (current <= 0) {
            return Optional.empty();
        }
        return Optional.of(versions.get(--current));
    }

    /** Moves forward one version. @return the version to restore, or empty if already at the newest */
    public Optional<Memento> redo() {
        if (current < 0 || current >= versions.size() - 1) {
            return Optional.empty();
        }
        return Optional.of(versions.get(++current));
    }

    public Optional<Memento> current() {
        return current < 0 ? Optional.empty() : Optional.of(versions.get(current));
    }

    /** @return immutable snapshot of retained versions, oldest first */
    public List<Memento> versions() {
        return List.copyOf(versions);
    }

    public int size() {
        return versions.size();
    }

    public int capacity() {
        return capacity;
    }
}
