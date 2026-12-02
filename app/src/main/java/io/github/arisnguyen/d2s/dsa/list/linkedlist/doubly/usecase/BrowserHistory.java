package io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.usecase;

import java.util.Objects;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.DoublyLinkedList;

/**
 * Browser back/forward navigation built on {@link DoublyLinkedList}.
 *
 * <p>
 * <b>Why a doubly linked list:</b> history is a line of pages with a "you are
 * here" marker that moves both ways. Back and forward are O(1) pointer hops on
 * a {@link DoublyLinkedList.Cursor}; visiting a new page discards the forward
 * pages and appends the new one at the marker, again without shifting. The
 * oldest page is dropped from the head in O(1) when the history is full.
 *
 * <p>
 * <b>Complexity:</b> {@code back}, {@code forward}, {@code current}: O(1);
 * {@code visit}: O(k) for k discarded forward pages (amortized O(1) because
 * each page is discarded at most once).
 */
public final class BrowserHistory {

    private final int maxEntries;
    private final DoublyLinkedList<HistoryEntry> entries = new DoublyLinkedList<>();
    private DoublyLinkedList<HistoryEntry>.Cursor cursor;

    /**
     * @param maxEntries maximum pages kept, at least 1
     * @param home       the first page, already loaded
     */
    public BrowserHistory(int maxEntries, HistoryEntry home) {
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be at least 1: " + maxEntries);
        }
        Objects.requireNonNull(home, "home must not be null");
        this.maxEntries = maxEntries;
        entries.addLast(home);
        cursor = entries.cursorAtLast();
    }

    /** Page currently shown. */
    public HistoryEntry current() {
        return cursor.current();
    }

    /** Navigates to a new page, discarding any forward history. */
    public void visit(HistoryEntry page) {
        Objects.requireNonNull(page, "page must not be null");
        cursor.truncateAfter();
        cursor.insertAfterAndMove(page);
        if (entries.size() > maxEntries) {
            entries.removeFirst();
            // removing from the head invalidates the cursor; the current page is the tail
            cursor = entries.cursorAtLast();
        }
    }

    public boolean canGoBack() {
        return cursor.hasPrevious();
    }

    public boolean canGoForward() {
        return cursor.hasNext();
    }

    /** Steps back one page; empty (and no movement) at the oldest page. */
    public Optional<HistoryEntry> back() {
        return canGoBack() ? Optional.of(cursor.moveToPrevious()) : Optional.empty();
    }

    /** Steps forward one page; empty (and no movement) at the newest page. */
    public Optional<HistoryEntry> forward() {
        return canGoForward() ? Optional.of(cursor.moveToNext()) : Optional.empty();
    }

    /** Number of pages remembered. */
    public int size() {
        return entries.size();
    }
}
