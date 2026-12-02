package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.arisnguyen.d2s.dsa.hashtable.HashTableADT;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.OpenAddressingHashTableFactory;
import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * Use case: in-memory user session store (no expiry; sessions live until explicitly closed).
 * <p>
 * Problem: every web request carries a session id and must be resolved to its session in O(1) while users log in
 * and out all day. That is a heavy insert/remove churn, which is exactly where open addressing needs tombstone
 * handling: this store uses double hashing, whose probe sequences differ per key so session ids (often with
 * similar prefixes) do not cluster.
 * <p>
 * Complexity: {@code open}, {@code find}, {@code close} expected O(1); {@code closeAllFor} O(capacity + k).
 */
public final class SessionStore {
    private final HashTableADT<String, Session> sessionsById =
            OpenAddressingHashTableFactory.<String, Session>createDoubleHashing().build();
    private final Supplier<String> idGenerator;
    private final Clock clock;

    /**
     * @param idGenerator produces unique, unguessable ids (inject a secure generator in production)
     * @param clock       time source, injectable for deterministic tests
     */
    public SessionStore(Supplier<String> idGenerator, Clock clock) {
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /** Opens a new session for the user. */
    public Session open(String userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        String id = this.idGenerator.get();
        if (this.sessionsById.has(id))
            throw new IllegalStateException("Session id collision: " + id);

        Session session = new Session(id, userId, this.clock.instant());
        this.sessionsById.insert(id, session);
        return session;
    }

    /** @return the session, or empty when the id is unknown or already closed */
    public Optional<Session> find(String sessionId) {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        return Optional.ofNullable(this.sessionsById.get(sessionId));
    }

    /** @return true when a session was closed, false when it did not exist */
    public boolean close(String sessionId) {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        return this.sessionsById.remove(sessionId) != null;
    }

    /**
     * Closes every session of a user ("log out everywhere").
     *
     * @return number of sessions closed
     */
    public int closeAllFor(String userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        // Iterate over a snapshot: removing while iterating the table would fail fast.
        ArrayList<Session> snapshot = this.sessionsById.values();
        int closed = 0;
        for (Session session : snapshot) {
            if (session.userId().equals(userId) && this.sessionsById.remove(session.id()) != null)
                closed++;
        }
        return closed;
    }

    public int activeCount() {
        return this.sessionsById.size();
    }
}
