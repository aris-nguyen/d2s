package io.github.arisnguyen.d2s.dsa.hashtable.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Hash table use cases")
class HashTableUseCasesTest {

    @Nested
    @DisplayName("SessionStore")
    class SessionStoreTest {
        private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        private final AtomicInteger ids = new AtomicInteger();
        private final SessionStore store = new SessionStore(() -> "s" + ids.incrementAndGet(), clock);

        @Test
        @DisplayName("opened session can be found with its owner and timestamp")
        void openAndFind() {
            Session session = store.open("alice");

            assertEquals(session, store.find(session.id()).orElseThrow());
            assertEquals("alice", session.userId());
            assertEquals(clock.instant(), session.createdAt());
        }

        @Test
        @DisplayName("closed session is gone and closing twice reports false")
        void close() {
            Session session = store.open("alice");

            assertTrue(store.close(session.id()));
            assertFalse(store.close(session.id()));
            assertTrue(store.find(session.id()).isEmpty());
        }

        @Test
        @DisplayName("closeAllFor only affects the given user")
        void closeAllFor() {
            store.open("alice");
            store.open("alice");
            Session bob = store.open("bob");

            assertEquals(2, store.closeAllFor("alice"));
            assertEquals(1, store.activeCount());
            assertTrue(store.find(bob.id()).isPresent());
        }

        @Test
        @DisplayName("survives heavy open/close churn without losing live sessions")
        void churn() {
            Session keeper = store.open("keeper");
            for (int i = 0; i < 2_000; i++)
                store.close(store.open("user" + i).id());

            assertEquals(1, store.activeCount());
            assertTrue(store.find(keeper.id()).isPresent());
        }

        @Test
        @DisplayName("duplicate ids from the generator are rejected")
        void idCollision() {
            SessionStore constant = new SessionStore(() -> "same", clock);
            constant.open("a");

            assertThrows(IllegalStateException.class, () -> constant.open("b"));
        }

        @Test
        @DisplayName("null arguments are rejected with clear messages")
        void nulls() {
            assertThrows(NullPointerException.class, () -> store.open(null));
            assertThrows(NullPointerException.class, () -> store.find(null));
            assertThrows(NullPointerException.class, () -> new SessionStore(null, clock));
            assertThrows(IllegalArgumentException.class, () -> new Session(" ", "u", clock.instant()));
        }
    }

    @Nested
    @DisplayName("WordFrequencyCounter")
    class WordFrequencyCounterTest {
        private final WordFrequencyCounter counter = new WordFrequencyCounter();

        @Test
        @DisplayName("counts case-insensitively and ignores punctuation")
        void counts() {
            counter.add("To be, or not to BE.");

            assertEquals(2, counter.countOf("to"));
            assertEquals(2, counter.countOf("Be"));
            assertEquals(0, counter.countOf("missing"));
            assertEquals(6, counter.totalWords());
            assertEquals(4, counter.distinctWords());
        }

        @Test
        @DisplayName("top returns most frequent first, ties alphabetical")
        void top() {
            counter.add("b a c a b a");

            assertEquals(java.util.List.of(new WordCount("a", 3), new WordCount("b", 2)), counter.top(2));
            assertEquals(3, counter.top(10).size());
            assertTrue(counter.top(0).isEmpty());
            assertThrows(IllegalArgumentException.class, () -> counter.top(-1));
        }

        @Test
        @DisplayName("accumulates across calls and handles many distinct words")
        void manyWords() {
            for (int i = 0; i < 5_000; i++)
                counter.add("w" + i + " common");

            assertEquals(5_000, counter.countOf("common"));
            assertEquals(5_001, counter.distinctWords());
            assertEquals(1, counter.countOf("w4999"));
        }

        @Test
        @DisplayName("negative word counts are rejected")
        void wordCountRecord() {
            assertThrows(IllegalArgumentException.class, () -> new WordCount("x", -1));
        }
    }

    @Nested
    @DisplayName("SkuInventoryIndex")
    class SkuInventoryIndexTest {
        private final SkuInventoryIndex index = new SkuInventoryIndex();
        private final Sku sku = new Sku("ABC-0001");

        @Test
        @DisplayName("SKU format is validated")
        void skuFormat() {
            assertThrows(IllegalArgumentException.class, () -> new Sku("abc-1"));
            assertThrows(NullPointerException.class, () -> new Sku(null));
        }

        @Test
        @DisplayName("register, receive and reserve update the quantity")
        void stockMovements() {
            index.register(sku, "Widget", 5);
            index.receive(sku, 5);
            index.reserve(sku, 3);

            assertEquals(7, index.lookup(sku).orElseThrow().quantity());
        }

        @Test
        @DisplayName("reserving more than available fails and leaves stock untouched")
        void insufficientStock() {
            index.register(sku, "Widget", 2);

            assertThrows(InsufficientStockException.class, () -> index.reserve(sku, 3));
            assertEquals(2, index.lookup(sku).orElseThrow().quantity());
        }

        @Test
        @DisplayName("duplicate registration and unknown SKUs are rejected")
        void invalidOperations() {
            index.register(sku, "Widget", 1);

            assertThrows(IllegalStateException.class, () -> index.register(sku, "Other", 1));
            assertThrows(IllegalArgumentException.class, () -> index.receive(new Sku("ZZZ-9999"), 1));
            assertThrows(IllegalArgumentException.class, () -> index.receive(sku, 0));
        }

        @Test
        @DisplayName("discontinued products disappear and low stock is reported")
        void discontinueAndLowStock() {
            Sku other = new Sku("DEF-0002");
            index.register(sku, "Widget", 1);
            index.register(other, "Gadget", 50);

            assertEquals(1, index.lowStock(5).size());
            assertTrue(index.discontinue(sku));
            assertFalse(index.discontinue(sku));
            assertEquals(1, index.productCount());
            assertTrue(index.lowStock(5).isEmpty());
        }

        @Test
        @DisplayName("scales to thousands of products")
        void scale() {
            for (int i = 0; i < 3_000; i++)
                index.register(new Sku(String.format("ABC-%04d", i)), "item" + i, i);

            assertEquals(3_000, index.productCount());
            assertEquals(1234, index.lookup(new Sku("ABC-1234")).orElseThrow().quantity());
            assertNotEquals(index.lookup(new Sku("ABC-0001")), index.lookup(new Sku("ABC-0002")));
        }
    }
}
