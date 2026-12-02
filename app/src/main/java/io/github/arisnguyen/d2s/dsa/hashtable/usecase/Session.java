package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import java.time.Instant;
import java.util.Objects;

/**
 * An authenticated user session.
 *
 * @param id        opaque, unguessable session identifier (the hash table key)
 * @param userId    owner of the session
 * @param createdAt moment the session was opened
 */
public record Session(String id, String userId, Instant createdAt) {
    public Session {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        if (id.isBlank())
            throw new IllegalArgumentException("id must not be blank");
        if (userId.isBlank())
            throw new IllegalArgumentException("userId must not be blank");
    }
}
