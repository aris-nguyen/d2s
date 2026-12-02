package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

/**
 * Fetches one page from a remote paginated API.
 *
 * @param <T> item type
 */
@FunctionalInterface
public interface PageFetcher<T> {

    /**
     * @param token cursor returned by the previous page, or {@code null} for the first page
     * @return the requested page, never {@code null}
     */
    Page<T> fetch(String token);
}
