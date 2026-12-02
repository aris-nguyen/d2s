package io.github.arisnguyen.d2s.pattern.behavioral.memento;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Document editor memento")
class MementoTest {

    private Editor editor;

    @BeforeEach
    void setUp() {
        editor = new Editor(Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC));
    }

    @Nested
    @DisplayName("snapshot and restore")
    class SnapshotRestore {
        @Test
        @DisplayName("restores title, content and cursor")
        void restoreAll() {
            editor.setTitle("T1");
            editor.insert("hello");
            Memento m = editor.snapshot("v");
            editor.setTitle("T2");
            editor.insert(" world");
            editor.moveCursor(0);

            editor.restore(m);

            assertEquals("T1", editor.title());
            assertEquals("hello", editor.content());
            assertEquals(5, editor.cursor());
        }

        @Test
        @DisplayName("later edits do not alter an existing snapshot")
        void immutable() {
            editor.insert("a");
            Memento m = editor.snapshot("v");
            editor.insert("b");
            editor.restore(m);
            assertEquals("a", editor.content());
        }

        @Test
        @DisplayName("versions increase and carry metadata")
        void metadata() {
            Memento a = editor.snapshot("first");
            Memento b = editor.snapshot("second");
            assertEquals(1, a.version());
            assertEquals(2, b.version());
            assertEquals("second", b.label());
            assertEquals(Instant.parse("2025-01-01T00:00:00Z"), b.savedAt());
        }

        @Test
        @DisplayName("foreign mementos and nulls are rejected")
        void foreign() {
            Memento fake = new Memento() {
                public int version() { return 1; }
                public String label() { return "x"; }
                public Instant savedAt() { return Instant.EPOCH; }
            };
            assertThrows(IllegalArgumentException.class, () -> editor.restore(fake));
            assertThrows(NullPointerException.class, () -> editor.restore(null));
            assertThrows(IllegalArgumentException.class, () -> editor.moveCursor(1));
        }
    }

    @Nested
    @DisplayName("history")
    class Hist {
        @Test
        @DisplayName("undo and redo walk the versions")
        void undoRedo() {
            EditorSession s = new EditorSession(editor, new History(10));
            editor.insert("Draft 1");
            s.commit("d1");
            editor.insert(" + 2");
            s.commit("d2");
            editor.insert(" + 3");

            // the uncommitted " + 3" is discarded: undo steps from the last commit (d2) to d1
            assertTrue(s.undo());
            assertEquals("Draft 1", editor.content());
            assertTrue(s.undo());
            assertEquals("", editor.content());
            assertFalse(s.undo());
            assertTrue(s.redo());
            assertEquals("Draft 1", editor.content());
            assertTrue(s.redo());
            assertEquals("Draft 1 + 2", editor.content());
            assertFalse(s.redo());
        }

        @Test
        @DisplayName("redo at the newest version is a no-op")
        void redoEnd() {
            EditorSession s = new EditorSession(editor, new History(3));
            assertFalse(s.redo());
        }

        @Test
        @DisplayName("committing after undo discards the redo branch")
        void branchDiscard() {
            EditorSession s = new EditorSession(editor, new History(10));
            editor.insert("a");
            s.commit("a");
            s.undo();
            editor.insert("b");
            s.commit("b");
            assertFalse(s.redo());
            assertEquals(List.of("initial", "b"), s.versions().stream().map(Memento::label).toList());
        }

        @Test
        @DisplayName("capacity evicts the oldest versions")
        void bounded() {
            History h = new History(3);
            EditorSession s = new EditorSession(editor, h);
            for (int i = 1; i <= 4; i++) {
                editor.insert(String.valueOf(i));
                s.commit("c" + i);
            }
            assertEquals(3, h.size());
            assertEquals(List.of("c2", "c3", "c4"), s.versions().stream().map(Memento::label).toList());
            s.undo();
            s.undo();
            assertFalse(s.undo());
            assertEquals("12", editor.content());
        }

        @Test
        @DisplayName("versions list is an immutable snapshot")
        void immutableList() {
            EditorSession s = new EditorSession(editor, new History(3));
            assertThrows(UnsupportedOperationException.class, () -> s.versions().clear());
            assertThrows(IllegalArgumentException.class, () -> new History(0));
            assertThrows(NullPointerException.class, () -> new EditorSession(null, new History(1)));
        }
    }
}
