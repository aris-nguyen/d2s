package io.github.arisnguyen.d2s.pattern.creational.singleton;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Append-only audit trail using classic double-checked locking.
 *
 * <p><b>Problem solved:</b> all subsystems must write to one ordered audit trail. This variant
 * shows lazy creation with a {@code volatile} field and double-checked locking, useful when the
 * holder idiom is not available (for example when creation needs runtime arguments).
 *
 * <p><b>Participants:</b> {@code AuditLog} is the singleton; {@code volatile} guarantees safe
 * publication so other threads never observe a partially constructed instance.
 *
 * <p><b>When not to use:</b> when a holder or enum singleton is enough, because it is simpler and
 * less error-prone. Do not use a singleton for audit trails that must be partitioned or persisted
 * independently; inject a log instead.
 */
public final class AuditLog {

    private static volatile AuditLog instance;

    private final List<String> entries = new CopyOnWriteArrayList<>();

    private AuditLog() {
    }

    /** Returns the shared instance, creating it on first use. */
    public static AuditLog getInstance() {
        AuditLog local = instance;
        if (local == null) {
            synchronized (AuditLog.class) {
                local = instance;
                if (local == null) {
                    local = new AuditLog();
                    instance = local;
                }
            }
        }
        return local;
    }

    /** Appends an entry. */
    public void record(String entry) {
        entries.add(Objects.requireNonNull(entry, "entry must not be null"));
    }

    /** Returns an immutable copy of the entries recorded so far. */
    public List<String> entries() {
        return List.copyOf(entries);
    }

    /** Removes all entries; intended for tests. */
    public void clear() {
        entries.clear();
    }
}
