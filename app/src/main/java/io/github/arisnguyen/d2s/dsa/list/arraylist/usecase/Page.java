package io.github.arisnguyen.d2s.dsa.list.arraylist.usecase;

import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

/**
 * One page of a larger, ordered result set.
 *
 * @param items      the elements on this page (a private copy)
 * @param pageNumber zero-based page index
 * @param pageSize   maximum elements per page, at least 1
 * @param totalItems number of elements across all pages
 * @param <T>        element type
 */
public record Page<T>(ArrayList<T> items, int pageNumber, int pageSize, int totalItems) {

    public Page {
        Objects.requireNonNull(items, "items must not be null");
        if (pageNumber < 0) {
            throw new IllegalArgumentException("pageNumber must not be negative: " + pageNumber);
        }
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be at least 1: " + pageSize);
        }
        if (totalItems < 0) {
            throw new IllegalArgumentException("totalItems must not be negative: " + totalItems);
        }
    }

    /** Number of pages needed to show every element (0 when empty). */
    public int totalPages() {
        return (int) ((totalItems + (long) pageSize - 1) / pageSize);
    }

    /** {@code true} when a page after this one exists. */
    public boolean hasNext() {
        return pageNumber + 1 < totalPages();
    }
}
