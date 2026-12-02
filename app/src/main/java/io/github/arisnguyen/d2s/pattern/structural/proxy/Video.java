package io.github.arisnguyen.d2s.pattern.structural.proxy;

import java.util.Objects;

/**
 * Immutable video description.
 *
 * @param id      unique id
 * @param title   display title
 * @param premium whether only premium subscribers may watch it
 */
public record Video(String id, String title, boolean premium) {

    public Video {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be null or blank");
        }
        Objects.requireNonNull(title, "title must not be null");
    }
}
