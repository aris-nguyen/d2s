package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Paginated order history iterator")
class IteratorTest {

    private static List<OrderSummary> orders(int n) {
        List<OrderSummary> list = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            list.add(new OrderSummary("O" + i, Instant.EPOCH.plusSeconds(i), BigDecimal.TEN));
        }
        return list;
    }

    @Nested
    @DisplayName("traversal")
    class Traversal {
        @Test
        @DisplayName("visits every item across pages in order")
        void allItems() {
            OrderHistoryApi api = new OrderHistoryApi(orders(7), 3);
            List<String> ids = new ArrayList<>();
            for (OrderSummary o : api.history()) {
                ids.add(o.id());
            }
            assertEquals(List.of("O1", "O2", "O3", "O4", "O5", "O6", "O7"), ids);
            assertEquals(3, api.calls());
        }

        @Test
        @DisplayName("exact multiple of page size ends without an extra page")
        void exactMultiple() {
            OrderHistoryApi api = new OrderHistoryApi(orders(6), 3);
            assertEquals(6, api.history().stream().count());
            assertEquals(2, api.calls());
        }

        @Test
        @DisplayName("empty history yields nothing and next() throws")
        void empty() {
            OrderHistoryApi api = new OrderHistoryApi(List.of(), 5);
            Iterator<OrderSummary> it = api.history().iterator();
            assertFalse(it.hasNext());
            assertThrows(NoSuchElementException.class, it::next);
        }

        @Test
        @DisplayName("each iterator() call restarts from the first page")
        void restarts() {
            OrderHistoryApi api = new OrderHistoryApi(orders(4), 2);
            PagedIterable<OrderSummary> history = api.history();
            assertEquals(4, history.stream().count());
            assertEquals(4, history.stream().count());
        }
    }

    @Nested
    @DisplayName("laziness")
    class Laziness {
        @Test
        @DisplayName("fetches nothing until used and one page at a time")
        void lazy() {
            OrderHistoryApi api = new OrderHistoryApi(orders(10), 4);
            Iterator<OrderSummary> it = api.history().iterator();
            assertEquals(0, api.calls());
            it.next();
            assertEquals(1, api.calls());
            it.next(); it.next(); it.next();
            assertEquals(1, api.calls());
            it.next();
            assertEquals(2, api.calls());
        }

        @Test
        @DisplayName("short-circuiting stream stops fetching")
        void shortCircuit() {
            OrderHistoryApi api = new OrderHistoryApi(orders(100), 10);
            assertEquals("O1", api.history().stream().findFirst().orElseThrow().id());
            assertEquals(1, api.calls());
        }

        @Test
        @DisplayName("empty intermediate pages are skipped")
        void emptyPages() {
            PageFetcher<String> fetcher = token -> token == null
                    ? new Page<>(List.of(), "a")
                    : token.equals("a") ? new Page<>(List.of(), "b") : Page.last(List.of("x"));
            assertEquals(List.of("x"), new PagedIterable<>(fetcher).stream().toList());
        }
    }

    @Nested
    @DisplayName("guards")
    class Guards {
        @Test
        @DisplayName("a cursor that does not advance fails fast")
        void stuckCursor() {
            PagedIterable<String> stuck = new PagedIterable<>(token -> new Page<>(List.of(), "same"));
            assertThrows(IllegalStateException.class, () -> stuck.iterator().hasNext());
        }

        @Test
        @DisplayName("remove is unsupported and page items are immutable")
        void immutability() {
            OrderHistoryApi api = new OrderHistoryApi(orders(2), 2);
            Iterator<OrderSummary> it = api.history().iterator();
            it.next();
            assertThrows(UnsupportedOperationException.class, it::remove);
            assertThrows(UnsupportedOperationException.class, () -> api.fetchPage(null).items().clear());
        }

        @Test
        @DisplayName("null and invalid arguments are rejected")
        void nulls() {
            assertThrows(NullPointerException.class, () -> new PagedIterable<String>(null));
            assertThrows(IllegalArgumentException.class, () -> new OrderHistoryApi(List.of(), 0));
            assertThrows(IllegalArgumentException.class, () -> new OrderHistoryApi(orders(1), 1).fetchPage("junk"));
            assertThrows(IllegalArgumentException.class,
                    () -> new OrderSummary("x", Instant.EPOCH, BigDecimal.valueOf(-1)));
        }
    }
}
