package io.github.arisnguyen.d2s.dsa.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import io.github.arisnguyen.d2s.dsa.list.arraylist.ArrayList;

@DisplayName("BinarySearchTree ordered queries")
class BinarySearchTreeOrderedQueriesTest {

    private static BinarySearchTree<Integer> treeOf(int... values) {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        for (int value : values)
            tree.add(value);
        return tree;
    }

    private static String join(Iterable<Integer> items) {
        StringBuilder sb = new StringBuilder();
        for (int item : items)
            sb.append(sb.length() == 0 ? "" : ",").append(item);
        return sb.toString();
    }

    @Nested
    @DisplayName("floor / ceiling / lower / higher")
    class Neighbours {
        private final BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        @Test
        @DisplayName("exact matches are returned by floor and ceiling but skipped by lower and higher")
        void exact() {
            assertEquals(Optional.of(40), tree.floor(40));
            assertEquals(Optional.of(40), tree.ceiling(40));
            assertEquals(Optional.of(30), tree.lower(40));
            assertEquals(Optional.of(50), tree.higher(40));
        }

        @Test
        @DisplayName("values between elements find their neighbours")
        void between() {
            assertEquals(Optional.of(40), tree.floor(45));
            assertEquals(Optional.of(50), tree.ceiling(45));
            assertEquals(Optional.of(40), tree.lower(45));
            assertEquals(Optional.of(50), tree.higher(45));
        }

        @Test
        @DisplayName("values outside the stored range yield empty or the extreme")
        void outside() {
            assertEquals(Optional.empty(), tree.floor(10));
            assertEquals(Optional.of(20), tree.ceiling(10));
            assertEquals(Optional.of(80), tree.floor(1000));
            assertEquals(Optional.empty(), tree.ceiling(1000));
            assertEquals(Optional.empty(), tree.lower(20));
            assertEquals(Optional.empty(), tree.higher(80));
        }

        @Test
        @DisplayName("empty tree has no neighbours and null arguments are rejected")
        void emptyAndNull() {
            BinarySearchTree<Integer> empty = new BinarySearchTree<>();

            assertEquals(Optional.empty(), empty.floor(1));
            assertEquals(Optional.empty(), empty.ceiling(1));
            assertThrows(NullPointerException.class, () -> tree.floor(null));
            assertThrows(NullPointerException.class, () -> tree.ceiling(null));
            assertThrows(NullPointerException.class, () -> tree.lower(null));
            assertThrows(NullPointerException.class, () -> tree.higher(null));
        }
    }

    @Nested
    @DisplayName("range")
    class Range {
        private final BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        @Test
        @DisplayName("bounds are inclusive and results ascending")
        void inclusive() {
            assertEquals("30,40,50,60", join(tree.range(30, 60)));
        }

        @Test
        @DisplayName("bounds need not be stored elements")
        void looseBounds() {
            assertEquals("40,50,60", join(tree.range(35, 65)));
            assertEquals("20,30,40,50,60,70,80", join(tree.range(-100, 100)));
        }

        @Test
        @DisplayName("empty intervals return nothing")
        void empty() {
            assertTrue(tree.range(41, 49).isEmpty());
            assertTrue(tree.range(100, 200).isEmpty());
            assertEquals("50", join(tree.range(50, 50)));
            assertTrue(new BinarySearchTree<Integer>().range(0, 10).isEmpty());
        }

        @Test
        @DisplayName("inverted or null bounds are rejected")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> tree.range(60, 30));
            assertThrows(NullPointerException.class, () -> tree.range(null, 30));
            assertThrows(NullPointerException.class, () -> tree.range(30, null));
        }

        @Test
        @DisplayName("matches a brute-force filter on a larger tree")
        void againstBruteForce() {
            BinarySearchTree<Integer> big = new BinarySearchTree<>();
            for (int i = 0; i < 500; i++)
                big.add((i * 7919) % 1009);

            ArrayList<Integer> result = big.range(100, 400);
            int expected = 0;
            for (int value : big)
                if (value >= 100 && value <= 400)
                    expected++;

            assertEquals(expected, result.size());
        }
    }

    @Nested
    @DisplayName("descending order and top-N")
    class Descending {
        private final BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        @Test
        @DisplayName("reverse in-order visits largest first")
        void reverseInOrder() {
            assertEquals("80,70,60,50,40,30,20", join(() -> tree.traverse(TreeTraversalOrder.REVERSE_IN_ORDER)));
        }

        @Test
        @DisplayName("largest returns up to n elements")
        void largest() {
            assertEquals("80,70,60", join(tree.largest(3)));
            assertEquals(7, tree.largest(100).size());
            assertTrue(tree.largest(0).isEmpty());
            assertThrows(IllegalArgumentException.class, () -> tree.largest(-1));
        }

        @Test
        @DisplayName("reverse iterator is fail-fast")
        void failFast() {
            Iterator<Integer> it = tree.traverse(TreeTraversalOrder.REVERSE_IN_ORDER);
            tree.add(90);

            assertThrows(ConcurrentModificationException.class, it::hasNext);
        }
    }

    @Nested
    @DisplayName("robustness")
    class Robustness {
        @Test
        @DisplayName("a fully degenerate tree of 50k nodes does not overflow the stack")
        void degenerate() {
            BinarySearchTree<Integer> tree = new BinarySearchTree<>();
            for (int i = 0; i < 50_000; i++)
                tree.add(i);

            assertEquals(50_000, tree.height());
            assertTrue(tree.contains(49_999));
            assertEquals(Optional.of(49_999), tree.floor(100_000));
            assertTrue(tree.remove(0));
            assertFalse(tree.contains(0));
            assertEquals(49_999, tree.size());
        }

        @Test
        @DisplayName("removal keeps the remaining elements sorted")
        void removalKeepsOrder() {
            BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80, 65, 75);
            tree.remove(50);
            tree.remove(70);
            tree.remove(20);

            assertEquals("30,40,60,65,75,80", join(tree));
        }
    }
}
