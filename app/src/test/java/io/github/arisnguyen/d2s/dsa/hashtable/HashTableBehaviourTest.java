package io.github.arisnguyen.d2s.dsa.hashtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.OpenAddressingHashTable;
import io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.OpenAddressingHashTableFactory;
import io.github.arisnguyen.d2s.dsa.hashtable.separatechaining.SeparateChainingHashTable;

/** Contract checks that every hash table implementation must satisfy, plus implementation specific edge cases. */
@DisplayName("Hash table behaviour")
class HashTableBehaviourTest {

    private static Supplier<HashTableADT<Integer, String>>[] implementations() {
        @SuppressWarnings("unchecked")
        Supplier<HashTableADT<Integer, String>>[] all = new Supplier[] {
            (Supplier<HashTableADT<Integer, String>>) SeparateChainingHashTable::new,
            () -> OpenAddressingHashTableFactory.<Integer, String>createLinear(5).build(),
            () -> OpenAddressingHashTableFactory.<Integer, String>createQuadratic().build(),
            () -> OpenAddressingHashTableFactory.<Integer, String>createDoubleHashing().build()
        };
        return all;
    }

    @Nested
    @DisplayName("Shared contract")
    class SharedContract {
        @Test
        @DisplayName("insert/get/remove stay correct across many resizes and removals")
        void largeWorkload() {
            for (Supplier<HashTableADT<Integer, String>> factory : implementations()) {
                HashTableADT<Integer, String> table = factory.get();
                for (int i = 0; i < 3_000; i++)
                    assertNull(table.insert(i, "v" + i));
                for (int i = 0; i < 3_000; i += 2)
                    assertEquals("v" + i, table.remove(i));

                assertEquals(1_500, table.size());
                for (int i = 0; i < 3_000; i++)
                    assertEquals(i % 2 == 1, table.has(i));
                assertEquals(1_500, table.keys().size());
                assertEquals(1_500, table.values().size());
            }
        }

        @Test
        @DisplayName("null values are stored and distinguished from absent keys")
        void nullValues() {
            for (Supplier<HashTableADT<Integer, String>> factory : implementations()) {
                HashTableADT<Integer, String> table = factory.get();
                table.insert(1, null);

                assertTrue(table.has(1));
                assertNull(table.get(1));
                assertEquals("fallback", table.getOrDefault(2, "fallback"));
                assertNull(table.getOrDefault(1, "fallback"));
                assertEquals(1, table.values().size());
            }
        }

        @Test
        @DisplayName("merge combines existing values or inserts the first one")
        void merge() {
            for (Supplier<HashTableADT<Integer, String>> factory : implementations()) {
                HashTableADT<Integer, String> table = factory.get();

                assertEquals("a", table.merge(1, "a", String::concat));
                assertEquals("ab", table.merge(1, "b", String::concat));
                assertEquals(1, table.size());
                assertThrows(NullPointerException.class, () -> table.merge(1, "x", null));
            }
        }

        @Test
        @DisplayName("iterators fail fast when the table is structurally modified")
        void failFast() {
            for (Supplier<HashTableADT<Integer, String>> factory : implementations()) {
                HashTableADT<Integer, String> table = factory.get();
                table.insert(1, "a");
                table.insert(2, "b");

                Iterator<Integer> afterInsert = table.iterator();
                table.insert(3, "c");
                assertThrows(ConcurrentModificationException.class, afterInsert::next);

                Iterator<Integer> afterRemove = table.iterator();
                table.remove(1);
                assertThrows(ConcurrentModificationException.class, afterRemove::hasNext);

                Iterator<Integer> afterClear = table.iterator();
                table.clear();
                assertThrows(ConcurrentModificationException.class, afterClear::hasNext);
            }
        }

        @Test
        @DisplayName("replacing a value is not a structural modification")
        void replaceKeepsIterators() {
            for (Supplier<HashTableADT<Integer, String>> factory : implementations()) {
                HashTableADT<Integer, String> table = factory.get();
                table.insert(1, "a");
                Iterator<Integer> it = table.iterator();
                table.insert(1, "z");

                assertEquals(1, it.next());
                assertFalse(it.hasNext());
            }
        }

        @Test
        @DisplayName("tables are iterable with for-each")
        void forEach() {
            for (Supplier<HashTableADT<Integer, String>> factory : implementations()) {
                HashTableADT<Integer, String> table = factory.get();
                table.insert(10, "x");
                table.insert(20, "y");
                int sum = 0;
                for (int key : table)
                    sum += key;

                assertEquals(30, sum);
            }
        }
    }

    @Nested
    @DisplayName("Separate chaining")
    class SeparateChaining {
        @Test
        @DisplayName("invalid capacity and load factor are rejected")
        void validation() {
            assertThrows(IllegalArgumentException.class, () -> new SeparateChainingHashTable<String, String>(0));
            assertThrows(IllegalArgumentException.class, () -> new SeparateChainingHashTable<String, String>(4, 0f));
            assertThrows(IllegalArgumentException.class,
                    () -> new SeparateChainingHashTable<String, String>(4, Float.NaN));
        }

        @Test
        @DisplayName("load factors above 1 are supported and keep all entries")
        void highLoadFactor() {
            SeparateChainingHashTable<Integer, Integer> table = new SeparateChainingHashTable<>(2, 4f);
            for (int i = 0; i < 500; i++)
                table.insert(i, i);

            for (int i = 0; i < 500; i++)
                assertEquals(i, table.get(i));
        }
    }

    @Nested
    @DisplayName("Open addressing")
    class OpenAddressing {
        @Test
        @DisplayName("probe sequence survives removal of an earlier colliding key (tombstone)")
        void tombstoneKeepsChainReachable() {
            OpenAddressingHashTable<Integer, String> table =
                    OpenAddressingHashTableFactory.<Integer, String>createLinear(1).capacity(101).loadFactor(0.9f).build();
            // 1, 102, 203 share the same home slot in a 101 slot table.
            table.insert(1, "a");
            table.insert(102, "b");
            table.insert(203, "c");
            table.remove(102);

            assertEquals("c", table.get(203));
            assertFalse(table.has(102));
            assertNull(table.insert(102, "again"));
            assertEquals(3, table.size());
        }

        @Test
        @DisplayName("insert/remove churn never degrades into an unbounded probe or lost data")
        void churn() {
            OpenAddressingHashTable<Integer, Integer> table =
                    OpenAddressingHashTableFactory.<Integer, Integer>createQuadratic().build();
            table.insert(-1, -1);
            for (int i = 0; i < 20_000; i++) {
                table.insert(i, i);
                assertEquals(i, table.remove(i));
            }

            assertEquals(1, table.size());
            assertEquals(-1, table.get(-1));
        }

        @Test
        @DisplayName("negative and extreme hash codes are handled")
        void extremeHashes() {
            OpenAddressingHashTable<Integer, String> table =
                    OpenAddressingHashTableFactory.<Integer, String>createDoubleHashing().build();
            int[] keys = { Integer.MIN_VALUE, Integer.MAX_VALUE, -1, 0, -7919 };
            for (int key : keys)
                table.insert(key, "v" + key);

            for (int key : keys)
                assertEquals("v" + key, table.get(key));
        }

        @Test
        @DisplayName("builder rejects invalid configuration")
        void builderValidation() {
            assertThrows(IllegalArgumentException.class, () -> OpenAddressingHashTableFactory.createLinear(0));
            assertThrows(IllegalArgumentException.class,
                    () -> OpenAddressingHashTableFactory.createQuadratic().loadFactor(1.5f));
            assertThrows(NullPointerException.class, () -> new OpenAddressingHashTable.Builder<String, String>(null, null));
        }

        @Test
        @DisplayName("capacity is rounded up to a value the policy accepts")
        void capacityRounding() {
            OpenAddressingHashTable<Integer, Integer> table =
                    OpenAddressingHashTableFactory.<Integer, Integer>createLinear(13).capacity(13).build();
            for (int i = 0; i < 200; i++)
                table.insert(i, i);

            assertEquals(200, table.size());
            for (int i = 0; i < 200; i++)
                assertEquals(i, table.get(i));
        }
    }
}
