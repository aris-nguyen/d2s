package io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.usecase;

import java.util.Objects;

/**
 * A playable song. Immutable value object.
 *
 * @param title           song title
 * @param artist          performing artist
 * @param durationSeconds length in seconds, at least 1
 */
public record Track(String title, String artist, int durationSeconds) {

    public Track {
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(artist, "artist must not be null");
        if (title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (durationSeconds < 1) {
            throw new IllegalArgumentException("durationSeconds must be at least 1: " + durationSeconds);
        }
    }

    @Override
    public String toString() {
        return artist + " - " + title;
    }
}
