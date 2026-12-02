package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Lazily iterates every item of a cursor-paginated API, hiding the paging from the caller.
 *
 * <p><b>Problem:</b> an order-history endpoint returns 50 orders per call plus a cursor. Callers
 * want a plain {@code for} loop or stream, not manual token bookkeeping, and must not load
 * everything up-front.
 *
 * <p><b>Participants:</b> aggregate ({@code PagedIterable}, a standard {@link Iterable}),
 * iterator (the private cursor implementing {@link Iterator}), {@link PageFetcher} (the remote
 * call, injected), {@link Page} (one response).
 *
 * <p><b>Do not use</b> when the whole result fits comfortably in memory (return a {@code List}),
 * or when random access / total count is needed (cursor paging is forward-only).
 *
 * <p>Every call to {@link #iterator()} starts again from the first page. The returned iterators
 * are not thread-safe and do not support {@code remove}.
 *
 * @param <T> item type
 */
public final class PagedIterable<T> implements Iterable<T> {

    private final PageFetcher<T> fetcher;

    public PagedIterable(PageFetcher<T> fetcher) {
        this.fetcher = Objects.requireNonNull(fetcher, "fetcher");
    }

    @Override
    public Iterator<T> iterator() {
        return new PageCursor<>(fetcher);
    }

    /** @return a lazy sequential stream over all pages */
    public Stream<T> stream() {
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(iterator(), Spliterator.ORDERED), false);
    }

    private static final class PageCursor<T> implements Iterator<T> {
        private final PageFetcher<T> fetcher;
        private Iterator<T> current = java.util.Collections.emptyIterator();
        private String nextToken;
        private boolean started;
        private boolean exhausted;

        PageCursor(PageFetcher<T> fetcher) {
            this.fetcher = fetcher;
        }

        @Override
        public boolean hasNext() {
            while (!current.hasNext() && !exhausted) {
                loadNextPage();
            }
            return current.hasNext();
        }

        @Override
        public T next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No more items");
            }
            return current.next();
        }

        private void loadNextPage() {
            String requested = nextToken;
            Page<T> page = Objects.requireNonNull(fetcher.fetch(requested), "fetcher returned null page");
            if (started && page.nextToken() != null && page.nextToken().equals(requested)) {
                throw new IllegalStateException("Pagination cursor did not advance: " + requested);
            }
            started = true;
            current = page.items().iterator();
            nextToken = page.nextToken();
            exhausted = nextToken == null;
        }
    }
}
