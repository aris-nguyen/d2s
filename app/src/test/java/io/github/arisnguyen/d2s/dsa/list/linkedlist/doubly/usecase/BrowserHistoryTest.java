package io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.DoublyLinkedList;

@DisplayName("Browser history use case")
class BrowserHistoryTest {

    private static HistoryEntry page(String name) {
        return new HistoryEntry("https://x/" + name, name);
    }

    private BrowserHistory browser;

    @BeforeEach
    void setUp() {
        browser = new BrowserHistory(3, page("home"));
    }

    @Nested
    @DisplayName("navigation")
    class Navigation {
        @Test
        @DisplayName("starts on home with nowhere to go")
        void start() {
            assertEquals("home", browser.current().title());
            assertFalse(browser.canGoBack());
            assertFalse(browser.canGoForward());
            assertTrue(browser.back().isEmpty());
            assertTrue(browser.forward().isEmpty());
        }

        @Test
        @DisplayName("back and forward walk the visited pages")
        void backForward() {
            browser.visit(page("a"));
            browser.visit(page("b"));
            assertEquals("a", browser.back().orElseThrow().title());
            assertEquals("home", browser.back().orElseThrow().title());
            assertEquals("a", browser.forward().orElseThrow().title());
            assertTrue(browser.canGoForward());
        }

        @Test
        @DisplayName("visiting after going back discards forward pages")
        void visitTruncates() {
            browser.visit(page("a"));
            browser.visit(page("b"));
            browser.back();
            browser.visit(page("c"));
            assertFalse(browser.canGoForward());
            assertEquals(3, browser.size());
            assertEquals("a", browser.back().orElseThrow().title());
        }
    }

    @Nested
    @DisplayName("capacity")
    class Capacity {
        @Test
        @DisplayName("oldest page is evicted when full")
        void eviction() {
            browser.visit(page("a"));
            browser.visit(page("b"));
            browser.visit(page("c"));
            assertEquals(3, browser.size());
            assertEquals("c", browser.current().title());
            assertEquals("b", browser.back().orElseThrow().title());
            assertEquals("a", browser.back().orElseThrow().title());
            assertFalse(browser.canGoBack());
        }

        @Test
        @DisplayName("single-entry history keeps only the latest page")
        void singleEntry() {
            BrowserHistory tiny = new BrowserHistory(1, page("home"));
            tiny.visit(page("a"));
            assertEquals(1, tiny.size());
            assertEquals("a", tiny.current().title());
        }
    }

    @Nested
    @DisplayName("validation")
    class Validation {
        @Test
        @DisplayName("rejects invalid arguments")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> new BrowserHistory(0, page("h")));
            assertThrows(NullPointerException.class, () -> new BrowserHistory(1, null));
            assertThrows(NullPointerException.class, () -> browser.visit(null));
            assertThrows(IllegalArgumentException.class, () -> new HistoryEntry(" ", "t"));
        }
    }

    @Nested
    @DisplayName("cursor on DoublyLinkedList")
    class CursorTests {
        @Test
        @DisplayName("is invalidated by outside modification")
        void failFast() {
            DoublyLinkedList<String> list = new DoublyLinkedList<>();
            list.addLast("a");
            DoublyLinkedList<String>.Cursor cursor = list.cursorAtFirst();
            list.addLast("b");
            assertThrows(ConcurrentModificationException.class, cursor::current);
        }

        @Test
        @DisplayName("cannot open on an empty list and stops at both ends")
        void bounds() {
            DoublyLinkedList<String> list = new DoublyLinkedList<>();
            assertThrows(IllegalStateException.class, list::cursorAtLast);
            list.addLast("a");
            DoublyLinkedList<String>.Cursor cursor = list.cursorAtFirst();
            assertThrows(java.util.NoSuchElementException.class, cursor::moveToNext);
            assertThrows(java.util.NoSuchElementException.class, cursor::moveToPrevious);
        }
    }
}
