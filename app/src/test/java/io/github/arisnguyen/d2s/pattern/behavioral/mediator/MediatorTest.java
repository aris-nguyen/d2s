package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Chat room mediator")
class MediatorTest {

    private ChatMediator room;
    private ChatUser u1;
    private ChatUser u2;
    private ChatUser u3;

    @BeforeEach
    void setUp() {
        room = new ChatRoomMediator(Clock.fixed(Instant.parse("2025-01-01T10:00:00Z"), ZoneOffset.UTC));
        u1 = new ChatUser("User1", room);
        u2 = new ChatUser("User2", room);
        u3 = new ChatUser("User3", room);
        u1.join();
        u2.join();
        u3.join();
    }

    @Nested
    @DisplayName("broadcast")
    class Broadcast {
        @Test
        @DisplayName("reaches everyone except the sender")
        void broadcast() {
            u1.say("Hello Team");
            u2.say("Welcome!");
            assertEquals(List.of("Welcome!"), u1.receivedTexts());
            assertEquals(List.of("Hello Team"), u2.receivedTexts());
            assertEquals(List.of("Hello Team", "Welcome!"), u3.receivedTexts());
        }

        @Test
        @DisplayName("messages carry sender and timestamp")
        void metadata() {
            u1.say("hi");
            ChatMessage m = u2.inbox().get(0);
            assertEquals("User1", m.sender());
            assertFalse(m.isPrivate());
            assertEquals(Instant.parse("2025-01-01T10:00:00Z"), m.sentAt());
        }
    }

    @Nested
    @DisplayName("private messages")
    class Private {
        @Test
        @DisplayName("are delivered only to the recipient")
        void whisper() {
            u1.whisper("User2", "secret");
            assertEquals(List.of("secret"), u2.receivedTexts());
            assertTrue(u3.inbox().isEmpty());
            assertTrue(u2.inbox().get(0).isPrivate());
        }

        @Test
        @DisplayName("to unknown users or oneself are rejected")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> u1.whisper("Nobody", "x"));
            assertThrows(IllegalArgumentException.class, () -> u1.whisper("User1", "x"));
        }
    }

    @Nested
    @DisplayName("membership")
    class Membership {
        @Test
        @DisplayName("leaving stops delivery and sending")
        void leave() {
            u3.leave();
            u1.say("anyone?");
            assertTrue(u3.inbox().isEmpty());
            assertEquals(Set.of("User1", "User2"), room.memberNames());
            assertThrows(IllegalStateException.class, () -> u3.say("still here"));
        }

        @Test
        @DisplayName("duplicate names are rejected")
        void duplicate() {
            assertThrows(IllegalStateException.class, () -> new ChatUser("User1", room).join());
        }

        @Test
        @DisplayName("a stranger cannot send")
        void stranger() {
            ChatUser stranger = new ChatUser("Eve", room);
            assertThrows(IllegalStateException.class, () -> stranger.say("hi"));
        }

        @Test
        @DisplayName("snapshots are immutable")
        void immutable() {
            u1.say("x");
            assertThrows(UnsupportedOperationException.class, () -> u2.inbox().clear());
            assertThrows(UnsupportedOperationException.class, () -> room.memberNames().clear());
        }
    }

    @Nested
    @DisplayName("argument validation")
    class Validation {
        @Test
        @DisplayName("blank text and null arguments are rejected")
        void args() {
            assertThrows(IllegalArgumentException.class, () -> u1.say("  "));
            assertThrows(NullPointerException.class, () -> new ChatUser(null, room));
            assertThrows(NullPointerException.class, () -> new ChatUser("x", null));
            assertThrows(IllegalArgumentException.class, () -> new ChatUser(" ", room));
            assertThrows(NullPointerException.class, () -> room.join(null));
        }
    }
}
