package io.github.arisnguyen.d2s.dsa.tree.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

@DisplayName("Tree use cases")
class TreeUseCasesTest {

    @Nested
    @DisplayName("ProductCatalog")
    class ProductCatalogTest {
        private final ProductCatalog catalog = new ProductCatalog();

        ProductCatalogTest() {
            catalog.add(new Product("A", "cable", 900));
            catalog.add(new Product("B", "keyboard", 5_000));
            catalog.add(new Product("C", "headset", 5_000));
            catalog.add(new Product("D", "monitor", 20_000));
        }

        private String skus(ArrayList<Product> products) {
            StringBuilder sb = new StringBuilder();
            for (Product p : products)
                sb.append(p.sku());
            return sb.toString();
        }

        @Test
        @DisplayName("price range is inclusive, ascending and keeps same-priced products")
        void range() {
            assertEquals("BC", skus(catalog.searchByPrice(5_000, 5_000)));
            assertEquals("ABC", skus(catalog.searchByPrice(0, 5_000)));
            assertEquals("", skus(catalog.searchByPrice(901, 4_999)));
        }

        @Test
        @DisplayName("best within budget is the priciest affordable product")
        void budget() {
            assertEquals("C", catalog.bestWithinBudget(5_000).orElseThrow().sku());
            assertEquals("A", catalog.bestWithinBudget(4_999).orElseThrow().sku());
            assertTrue(catalog.bestWithinBudget(100).isEmpty());
        }

        @Test
        @DisplayName("cheapest at least finds the next price tier")
        void cheapestAtLeast() {
            assertEquals("B", catalog.cheapestAtLeast(5_000).orElseThrow().sku());
            assertEquals("D", catalog.cheapestAtLeast(5_001).orElseThrow().sku());
            assertTrue(catalog.cheapestAtLeast(20_001).isEmpty());
        }

        @Test
        @DisplayName("removed products vanish from searches and lookup")
        void remove() {
            assertTrue(catalog.remove("B"));
            assertFalse(catalog.remove("B"));

            assertEquals("C", skus(catalog.searchByPrice(5_000, 5_000)));
            assertTrue(catalog.findBySku("B").isEmpty());
            assertEquals(3, catalog.size());
        }

        @Test
        @DisplayName("invalid input is rejected")
        void invalid() {
            assertThrows(IllegalStateException.class, () -> catalog.add(new Product("A", "dup", 1)));
            assertThrows(IllegalArgumentException.class, () -> catalog.searchByPrice(10, 1));
            assertThrows(IllegalArgumentException.class, () -> new Product("X", "n", -1));
            assertThrows(NullPointerException.class, () -> catalog.add(null));
        }
    }

    @Nested
    @DisplayName("Leaderboard")
    class LeaderboardTest {
        private final Leaderboard board = new Leaderboard();

        @Test
        @DisplayName("top returns best scores first with alphabetical tie-break")
        void top() {
            board.submit("zoe", 10);
            board.submit("max", 30);
            board.submit("li", 30);
            board.submit("ana", 20);

            ArrayList<ScoreEntry> top = board.top(3);
            assertEquals(3, top.size());
            assertEquals(new ScoreEntry("li", 30), top.get(0));
            assertEquals(new ScoreEntry("max", 30), top.get(1));
            assertEquals(new ScoreEntry("ana", 20), top.get(2));
        }

        @Test
        @DisplayName("only a better score replaces the previous best of a player")
        void bestOnly() {
            assertTrue(board.submit("ana", 20));
            assertFalse(board.submit("ana", 20));
            assertFalse(board.submit("ana", 5));
            assertTrue(board.submit("ana", 25));

            assertEquals(1, board.playerCount());
            assertEquals(25, board.top(1).get(0).score());
            assertEquals(1, board.top(10).size());
        }

        @Test
        @DisplayName("rank is 1-based and empty for unknown players")
        void rank() {
            board.submit("a", 1);
            board.submit("b", 2);
            board.submit("c", 3);

            assertEquals(OptionalInt.of(1), board.rankOf("c"));
            assertEquals(OptionalInt.of(3), board.rankOf("a"));
            assertEquals(OptionalInt.empty(), board.rankOf("nobody"));
        }

        @Test
        @DisplayName("top of an empty board is empty and invalid input is rejected")
        void edgeCases() {
            assertTrue(board.top(5).isEmpty());
            assertThrows(IllegalArgumentException.class, () -> board.top(-1));
            assertThrows(IllegalArgumentException.class, () -> board.submit(" ", 1));
            assertThrows(NullPointerException.class, () -> board.submit(null, 1));
        }

        @Test
        @DisplayName("handles thousands of players")
        void scale() {
            for (int i = 0; i < 5_000; i++)
                board.submit("p" + i, (i * 37) % 1_000);

            assertEquals(5_000, board.playerCount());
            assertEquals(999, board.top(1).get(0).score());
        }
    }
}
