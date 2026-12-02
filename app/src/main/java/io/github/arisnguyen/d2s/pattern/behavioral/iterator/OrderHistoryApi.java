package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

import java.util.List;
import java.util.Objects;

/**
 * In-memory stand-in for a remote order-history endpoint that pages by offset-encoded cursor.
 * Counts calls so callers can observe laziness.
 */
public final class OrderHistoryApi {

    private final List<OrderSummary> orders;
    private final int pageSize;
    private int calls;

    /**
     * @param orders   all orders, newest first (defensively copied)
     * @param pageSize items per page, positive
     */
    public OrderHistoryApi(List<OrderSummary> orders, int pageSize) {
        this.orders = List.copyOf(Objects.requireNonNull(orders, "orders"));
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive: " + pageSize);
        }
        this.pageSize = pageSize;
    }

    /** Fetches a page; a {@code null} token means the first page. */
    public Page<OrderSummary> fetchPage(String token) {
        calls++;
        int from = token == null ? 0 : parse(token);
        int to = Math.min(from + pageSize, orders.size());
        String next = to < orders.size() ? "offset:" + to : null;
        return new Page<>(orders.subList(from, to), next);
    }

    /** @return lazily paged view over the whole history */
    public PagedIterable<OrderSummary> history() {
        return new PagedIterable<>(this::fetchPage);
    }

    /** @return number of remote calls made so far */
    public int calls() {
        return calls;
    }

    private int parse(String token) {
        try {
            int offset = Integer.parseInt(token.substring("offset:".length()));
            if (!token.startsWith("offset:") || offset < 0 || offset > orders.size()) {
                throw new IllegalArgumentException("Invalid page token: " + token);
            }
            return offset;
        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
            throw new IllegalArgumentException("Invalid page token: " + token, e);
        }
    }
}
