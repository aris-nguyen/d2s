package io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.usecase;

import java.util.Objects;

/**
 * A page in the browsing history. Immutable value object.
 *
 * @param url   address of the page, not blank
 * @param title page title
 */
public record HistoryEntry(String url, String title) {

    public HistoryEntry {
        Objects.requireNonNull(url, "url must not be null");
        Objects.requireNonNull(title, "title must not be null");
        if (url.isBlank()) {
            throw new IllegalArgumentException("url must not be blank");
        }
    }
}
