package io.github.arisnguyen.d2s.pattern.structural.proxy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Proxy Pattern - Video service (lazy, caching, access control)")
class VideoServiceProxyTest {

    /** Mutable clock for deterministic expiry tests. */
    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2025-01-01T00:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    /** Real-subject double that counts round trips. */
    private static final class CountingService implements VideoService {
        final AtomicInteger calls = new AtomicInteger();
        final RemoteVideoService real = new RemoteVideoService(List.of(
                new Video("free", "Free video", false), new Video("vip", "Premium video", true)));
        @Override public Video getVideo(String id) {
            calls.incrementAndGet();
            return real.getVideo(id);
        }
    }

    private CountingService remote;
    private TestClock clock;

    @BeforeEach
    void setUp() {
        remote = new CountingService();
        clock = new TestClock();
    }

    @Nested
    @DisplayName("LazyVideoServiceProxy")
    class Lazy {
        @Test
        @DisplayName("does not create the real service until first use, then only once")
        void lazyOnce() {
            var created = new AtomicInteger();
            var lazy = new LazyVideoServiceProxy(() -> { created.incrementAndGet(); return remote; });

            assertFalse(lazy.isInitialized());
            assertEquals(0, created.get());

            lazy.getVideo("free");
            lazy.getVideo("vip");

            assertTrue(lazy.isInitialized());
            assertEquals(1, created.get());
        }

        @Test
        @DisplayName("rejects a factory that returns null")
        void nullFactoryResult() {
            var lazy = new LazyVideoServiceProxy(() -> null);
            assertThrows(NullPointerException.class, () -> lazy.getVideo("free"));
        }
    }

    @Nested
    @DisplayName("CachingVideoServiceProxy")
    class Caching {
        @Test
        @DisplayName("serves repeated lookups from cache")
        void hits() {
            var cache = new CachingVideoServiceProxy(remote, Duration.ofMinutes(1), clock);

            Video first = cache.getVideo("free");
            Video second = cache.getVideo("free");

            assertSame(first, second);
            assertEquals(1, remote.calls.get());
            assertEquals(1, cache.hits());
            assertEquals(1, cache.misses());
        }

        @Test
        @DisplayName("refreshes after the TTL expires")
        void expiry() {
            var cache = new CachingVideoServiceProxy(remote, Duration.ofMinutes(1), clock);
            cache.getVideo("free");

            clock.advance(Duration.ofSeconds(59));
            cache.getVideo("free");
            assertEquals(1, remote.calls.get());

            clock.advance(Duration.ofSeconds(1));
            cache.getVideo("free");
            assertEquals(2, remote.calls.get());
        }

        @Test
        @DisplayName("does not cache failures")
        void failuresNotCached() {
            var cache = new CachingVideoServiceProxy(remote, Duration.ofMinutes(1), clock);

            assertThrows(VideoNotFoundException.class, () -> cache.getVideo("nope"));
            assertThrows(VideoNotFoundException.class, () -> cache.getVideo("nope"));
            assertEquals(2, remote.calls.get());
        }

        @Test
        @DisplayName("validates its arguments")
        void validation() {
            assertThrows(IllegalArgumentException.class,
                    () -> new CachingVideoServiceProxy(remote, Duration.ZERO, clock));
            assertThrows(NullPointerException.class,
                    () -> new CachingVideoServiceProxy(null, Duration.ofSeconds(1), clock));
        }
    }

    @Nested
    @DisplayName("AccessControlVideoServiceProxy")
    class AccessControl {
        private static AccessControlVideoServiceProxy.Viewer viewer(boolean premium) {
            return new AccessControlVideoServiceProxy.Viewer("alice", premium);
        }

        @Test
        @DisplayName("lets everyone watch free videos")
        void free() {
            var proxy = new AccessControlVideoServiceProxy(remote, viewer(false));
            assertEquals("Free video", proxy.getVideo("free").title());
        }

        @Test
        @DisplayName("denies premium videos to non-premium viewers")
        void denied() {
            var proxy = new AccessControlVideoServiceProxy(remote, viewer(false));
            assertThrows(AccessDeniedException.class, () -> proxy.getVideo("vip"));
        }

        @Test
        @DisplayName("allows premium viewers")
        void allowed() {
            var proxy = new AccessControlVideoServiceProxy(remote, viewer(true));
            assertTrue(proxy.getVideo("vip").premium());
        }
    }

    @Nested
    @DisplayName("Composed proxy chain")
    class Chain {
        @Test
        @DisplayName("a cached premium video is still denied to a non-premium viewer")
        void cacheDoesNotLeakPremiumContent() {
            var cache = new CachingVideoServiceProxy(remote, Duration.ofMinutes(1), clock);
            var premium = new AccessControlVideoServiceProxy(cache, new AccessControlVideoServiceProxy.Viewer("vip", true));
            var free = new AccessControlVideoServiceProxy(cache, new AccessControlVideoServiceProxy.Viewer("bob", false));

            premium.getVideo("vip"); // warms the shared cache

            assertThrows(AccessDeniedException.class, () -> free.getVideo("vip"));
            assertEquals(1, remote.calls.get());
        }

        @Test
        @DisplayName("access -> cache -> lazy -> remote connects once and hits remote once")
        void fullStack() {
            var connections = new AtomicInteger();
            var lazy = new LazyVideoServiceProxy(() -> { connections.incrementAndGet(); return remote; });
            VideoService stack = new AccessControlVideoServiceProxy(
                    new CachingVideoServiceProxy(lazy, Duration.ofMinutes(1), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                    new AccessControlVideoServiceProxy.Viewer("alice", false));

            stack.getVideo("free");
            stack.getVideo("free");

            assertEquals(1, connections.get());
            assertEquals(1, remote.calls.get());
        }
    }
}
