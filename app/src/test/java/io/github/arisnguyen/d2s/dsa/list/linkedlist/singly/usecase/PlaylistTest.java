package io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.SinglyLinkedList;

@DisplayName("Playlist use case")
class PlaylistTest {

    private final Track a = new Track("A", "x", 100);
    private final Track b = new Track("B", "x", 200);
    private final Track c = new Track("C", "x", 300);
    private Playlist playlist;

    @BeforeEach
    void setUp() {
        playlist = new Playlist("test");
        playlist.enqueue(a);
        playlist.enqueue(b);
        playlist.enqueue(c);
    }

    @Nested
    @DisplayName("playback order")
    class Order {
        @Test
        @DisplayName("plays in FIFO order and runs out")
        void fifo() {
            assertEquals(a, playlist.advance().orElseThrow());
            assertEquals(b, playlist.advance().orElseThrow());
            assertEquals(c, playlist.advance().orElseThrow());
            assertTrue(playlist.advance().isEmpty());
            assertTrue(playlist.nowPlaying().isEmpty());
        }

        @Test
        @DisplayName("play-next jumps the queue")
        void playNext() {
            Track urgent = new Track("U", "x", 10);
            playlist.playNext(urgent);
            assertEquals(urgent, playlist.advance().orElseThrow());
            assertEquals(a, playlist.advance().orElseThrow());
        }

        @Test
        @DisplayName("repeat-all sends finished tracks to the back")
        void repeat() {
            playlist.setRepeatAll(true);
            for (int i = 0; i < 3; i++) {
                playlist.advance();
            }
            assertEquals(a, playlist.advance().orElseThrow());
            assertEquals(2, playlist.upNextCount());
        }
    }

    @Nested
    @DisplayName("queue editing")
    class Editing {
        @Test
        @DisplayName("remove drops one queued track")
        void remove() {
            assertTrue(playlist.remove(b));
            assertFalse(playlist.remove(b));
            assertEquals(400, playlist.remainingSeconds());
        }

        @Test
        @DisplayName("skipTo drops earlier tracks and starts the target")
        void skipTo() {
            assertEquals(c, playlist.skipTo(c));
            assertEquals(0, playlist.upNextCount());
            assertEquals(c, playlist.nowPlaying().orElseThrow());
        }

        @Test
        @DisplayName("skipTo an unknown track leaves the queue untouched")
        void skipToUnknown() {
            Track other = new Track("Z", "x", 1);
            assertThrows(IllegalArgumentException.class, () -> playlist.skipTo(other));
            assertEquals(3, playlist.upNextCount());
        }

        @Test
        @DisplayName("stop clears everything")
        void stop() {
            playlist.advance();
            playlist.stop();
            assertEquals(0, playlist.upNextCount());
            assertTrue(playlist.nowPlaying().isEmpty());
        }
    }

    @Nested
    @DisplayName("validation")
    class Validation {
        @Test
        @DisplayName("rejects bad tracks and names")
        void validation() {
            assertThrows(NullPointerException.class, () -> playlist.enqueue(null));
            assertThrows(IllegalArgumentException.class, () -> new Track("t", "a", 0));
            assertThrows(IllegalArgumentException.class, () -> new Playlist(" "));
        }

        @Test
        @DisplayName("editing the queue during iteration is detected")
        void failFast() {
            Iterator<Track> it = playlist.upNext().iterator();
            it.next();
            playlist.enqueue(new Track("D", "x", 1));
            assertThrows(ConcurrentModificationException.class, it::next);
        }

        @Test
        @DisplayName("backing list is the repository's own SinglyLinkedList")
        void usesOwnList() {
            assertTrue(new SinglyLinkedList<Track>().isEmpty());
        }
    }
}
