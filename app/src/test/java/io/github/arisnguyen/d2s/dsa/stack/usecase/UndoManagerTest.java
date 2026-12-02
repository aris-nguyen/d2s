package io.github.arisnguyen.d2s.dsa.stack.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Editor undo/redo use case")
class UndoManagerTest {

    private TextDocument doc;
    private UndoManager manager;

    @BeforeEach
    void setUp() {
        doc = new TextDocument();
        manager = new UndoManager();
    }

    @Nested
    @DisplayName("undo")
    class Undo {
        @Test
        @DisplayName("reverts edits newest first")
        void lifo() {
            manager.run(new InsertText(doc, 0, "abc"));
            manager.run(new InsertText(doc, 3, "def"));
            manager.run(new DeleteText(doc, 1, 2));
            assertEquals("adef", doc.text());
            manager.undo();
            assertEquals("abcdef", doc.text());
            manager.undo();
            assertEquals("abc", doc.text());
            manager.undo();
            assertEquals("", doc.text());
            assertFalse(manager.canUndo());
        }

        @Test
        @DisplayName("fails when there is nothing to undo")
        void empty() {
            assertThrows(IllegalStateException.class, manager::undo);
            assertThrows(IllegalStateException.class, manager::nextUndoDescription);
        }
    }

    @Nested
    @DisplayName("redo")
    class Redo {
        @Test
        @DisplayName("replays undone edits oldest first")
        void replay() {
            manager.run(new InsertText(doc, 0, "a"));
            manager.run(new InsertText(doc, 1, "b"));
            manager.undo();
            manager.undo();
            manager.redo();
            assertEquals("a", doc.text());
            manager.redo();
            assertEquals("ab", doc.text());
            assertThrows(IllegalStateException.class, manager::redo);
        }

        @Test
        @DisplayName("a new edit discards the redo branch")
        void newEditClearsRedo() {
            manager.run(new InsertText(doc, 0, "a"));
            manager.undo();
            assertTrue(manager.canRedo());
            manager.run(new InsertText(doc, 0, "z"));
            assertFalse(manager.canRedo());
            assertEquals(1, manager.undoDepth());
        }

        @Test
        @DisplayName("a failing command is not recorded and redo is kept")
        void failingCommand() {
            manager.run(new InsertText(doc, 0, "a"));
            manager.undo();
            assertThrows(IllegalArgumentException.class, () -> manager.run(new InsertText(doc, 99, "x")));
            assertEquals(0, manager.undoDepth());
            assertEquals(1, manager.redoDepth());
        }
    }

    @Nested
    @DisplayName("commands")
    class Commands {
        @Test
        @DisplayName("describe themselves and validate arguments")
        void descriptions() {
            manager.run(new InsertText(doc, 0, "hi"));
            assertEquals("Insert \"hi\"", manager.nextUndoDescription());
            assertThrows(IllegalArgumentException.class, () -> new InsertText(doc, 0, ""));
            assertThrows(IllegalArgumentException.class, () -> new DeleteText(doc, 0, 0));
            assertThrows(NullPointerException.class, () -> manager.run(null));
        }

        @Test
        @DisplayName("undoing a delete that never ran is rejected")
        void deleteNeverRan() {
            assertThrows(IllegalStateException.class, () -> new DeleteText(doc, 0, 1).undo());
        }
    }
}
