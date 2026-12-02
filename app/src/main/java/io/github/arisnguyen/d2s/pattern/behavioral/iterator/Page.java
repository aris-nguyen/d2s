package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One page of a cursor-paginated API response.
 *
 * @param items     items on this page (defensively copied)
 * @param nextToken opaque cursor of the next page, or {@code null} on the last page
 * @param <T>       item type
 */
public record Page<T>(List<T> items, String nextToken) {

    public Page {
        Objects.requireNonNull(items, "items");
        items = List.copyOf(items);
    }

    public static <T> Page<T> last(List<T> items) {
        return new Page<>(items, null);
    }

    public Optional<String> next() {
        return Optional.ofNullable(nextToken);
    }
}
