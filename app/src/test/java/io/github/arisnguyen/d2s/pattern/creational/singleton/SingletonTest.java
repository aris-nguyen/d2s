package io.github.arisnguyen.d2s.pattern.creational.singleton;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Singleton pattern")
class SingletonTest {

    @BeforeEach
    @AfterEach
    void resetState() {
        ConfigRegistry.getInstance().clear();
        FeatureFlags.INSTANCE.reset();
        AuditLog.getInstance().clear();
    }

    @Nested
    @DisplayName("ConfigRegistry (holder idiom)")
    class Config {

        @Test
        @DisplayName("returns the same instance on every call")
        void sameInstance() {
            assertSame(ConfigRegistry.getInstance(), ConfigRegistry.getInstance());
        }

        @Test
        @DisplayName("state written by one caller is visible to another")
        void sharedState() {
            ConfigRegistry.getInstance().put("region", "eu-west-1");
            assertEquals("eu-west-1", ConfigRegistry.getInstance().require("region"));
        }

        @Test
        @DisplayName("require fails clearly for a missing key")
        void missingKey() {
            var ex = assertThrows(IllegalStateException.class, () -> ConfigRegistry.getInstance().require("nope"));
            assertTrue(ex.getMessage().contains("nope"));
        }

        @Test
        @DisplayName("getInt falls back to default and rejects malformed numbers")
        void getInt() {
            ConfigRegistry registry = ConfigRegistry.getInstance();
            assertEquals(7, registry.getInt("absent", 7));
            registry.put("port", "8080");
            assertEquals(8080, registry.getInt("port", 0));
            registry.put("bad", "abc");
            assertThrows(IllegalStateException.class, () -> registry.getInt("bad", 0));
        }

        @Test
        @DisplayName("rejects null and blank input")
        void validation() {
            ConfigRegistry registry = ConfigRegistry.getInstance();
            assertThrows(NullPointerException.class, () -> registry.put(null, "v"));
            assertThrows(NullPointerException.class, () -> registry.put("k", null));
            assertThrows(IllegalArgumentException.class, () -> registry.put(" ", "v"));
        }

        @Test
        @DisplayName("snapshot is immutable and detached")
        void snapshot() {
            ConfigRegistry registry = ConfigRegistry.getInstance();
            registry.put("a", "1");
            var snap = registry.snapshot();
            registry.put("b", "2");
            assertEquals(1, snap.size());
            assertThrows(UnsupportedOperationException.class, () -> snap.put("c", "3"));
        }
    }

    @Nested
    @DisplayName("FeatureFlags (enum singleton)")
    class Flags {

        @Test
        @DisplayName("flags default to disabled and can be toggled")
        void toggle() {
            assertFalse(FeatureFlags.INSTANCE.isEnabled("x"));
            FeatureFlags.INSTANCE.set("x", true);
            assertTrue(FeatureFlags.valueOf("INSTANCE").isEnabled("x"));
        }
    }

    @Nested
    @DisplayName("AuditLog (double-checked locking)")
    class Audit {

        @Test
        @DisplayName("entries are kept in order")
        void order() {
            AuditLog.getInstance().record("one");
            AuditLog.getInstance().record("two");
            assertEquals(List.of("one", "two"), AuditLog.getInstance().entries());
        }

        @Test
        @DisplayName("rejects null entries")
        void nullEntry() {
            assertThrows(NullPointerException.class, () -> AuditLog.getInstance().record(null));
        }
    }

    @Nested
    @DisplayName("Thread safety")
    class Concurrency {

        private static final int THREADS = 32;

        private <T> List<T> runConcurrently(Callable<T> task) throws Exception {
            ExecutorService pool = Executors.newFixedThreadPool(THREADS);
            try {
                CountDownLatch start = new CountDownLatch(1);
                List<Future<T>> futures = new ArrayList<>();
                for (int i = 0; i < THREADS; i++) {
                    futures.add(pool.submit(() -> {
                        start.await();
                        return task.call();
                    }));
                }
                start.countDown();
                List<T> results = new ArrayList<>();
                for (Future<T> f : futures) {
                    results.add(f.get(10, TimeUnit.SECONDS));
                }
                return results;
            } finally {
                pool.shutdownNow();
            }
        }

        @Test
        @DisplayName("all threads observe one ConfigRegistry and one AuditLog instance")
        void singleInstanceUnderContention() throws Exception {
            ConfigRegistry expectedConfig = ConfigRegistry.getInstance();
            AuditLog expectedLog = AuditLog.getInstance();
            runConcurrently(ConfigRegistry::getInstance).forEach(c -> assertSame(expectedConfig, c));
            runConcurrently(AuditLog::getInstance).forEach(l -> assertSame(expectedLog, l));
        }

        @Test
        @DisplayName("concurrent writes are not lost")
        void concurrentWrites() throws Exception {
            AtomicInteger counter = new AtomicInteger();
            runConcurrently(() -> {
                int n = counter.getAndIncrement();
                ConfigRegistry.getInstance().put("k" + n, "v");
                AuditLog.getInstance().record("e" + n);
                return n;
            });
            assertEquals(THREADS, ConfigRegistry.getInstance().snapshot().size());
            assertEquals(THREADS, AuditLog.getInstance().entries().size());
        }
    }
}
