package io.github.arisnguyen.d2s.pattern.structural.flyweight;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Flyweight Pattern - Map markers")
class MarkerFlyweightTest {

    @Nested
    @DisplayName("MarkerStyleFactory")
    class Factory {
        @Test
        @DisplayName("returns the very same instance for the same look")
        void sharesInstances() {
            var factory = new MarkerStyleFactory();

            assertSame(factory.styleFor("cafe", "#8B4513", 24), factory.styleFor("cafe", "#8B4513", 24));
            assertEquals(1, factory.createdCount());
        }

        @Test
        @DisplayName("distinguishes category, color and size")
        void distinctLooks() {
            var factory = new MarkerStyleFactory();

            var a = factory.styleFor("cafe", "#8B4513", 24);
            assertNotSame(a, factory.styleFor("atm", "#8B4513", 24));
            assertNotSame(a, factory.styleFor("cafe", "#000000", 24));
            assertNotSame(a, factory.styleFor("cafe", "#8B4513", 32));
            assertEquals(4, factory.createdCount());
        }

        @Test
        @DisplayName("reports a measurable reuse ratio")
        void reuseRatio() {
            var factory = new MarkerStyleFactory();
            assertEquals(0.0, factory.reuseRatio());

            for (int i = 0; i < 100; i++) {
                factory.styleFor("cafe", "#8B4513", 24);
            }

            assertEquals(100, factory.requestCount());
            assertEquals(0.99, factory.reuseRatio(), 1e-9);
        }

        @Test
        @DisplayName("creates exactly one instance under concurrent access")
        void threadSafe() throws Exception {
            var factory = new MarkerStyleFactory();
            Set<MarkerStyle> seen = ConcurrentHashMap.newKeySet();
            ExecutorService pool = Executors.newFixedThreadPool(8);
            try {
                List<Future<?>> futures = new ArrayList<>();
                for (int i = 0; i < 200; i++) {
                    futures.add(pool.submit(() -> seen.add(factory.styleFor("bus", "#FF0000", 16))));
                }
                for (Future<?> f : futures) {
                    f.get();
                }
            } finally {
                pool.shutdown();
            }
            assertEquals(1, factory.createdCount());
            assertEquals(1, seen.size());
        }

        @Test
        @DisplayName("rejects invalid looks")
        void validation() {
            var factory = new MarkerStyleFactory();
            assertThrows(IllegalArgumentException.class, () -> factory.styleFor(" ", "#FFFFFF", 10));
            assertThrows(IllegalArgumentException.class, () -> factory.styleFor("a", "red", 10));
            assertThrows(IllegalArgumentException.class, () -> factory.styleFor("a", "#FFFFFF", 0));
            assertThrows(NullPointerException.class, () -> factory.styleFor("a", null, 10));
        }
    }

    @Nested
    @DisplayName("MapLayer")
    class Layer {
        @Test
        @DisplayName("10,000 markers of two kinds share only two style instances")
        void massiveSharing() {
            var layer = new MapLayer(new MarkerStyleFactory());
            for (int i = 0; i < 10_000; i++) {
                layer.add(1, 1, "p" + i, i % 2 == 0 ? "cafe" : "atm", "#112233", 24);
            }

            assertEquals(10_000, layer.markers().size());
            assertEquals(2, layer.distinctStyleInstances());
        }

        @Test
        @DisplayName("keeps extrinsic state per marker while sharing the style")
        void extrinsicState() {
            var layer = new MapLayer(new MarkerStyleFactory());
            Marker a = layer.add(10, 20, "A", "cafe", "#112233", 24);
            Marker b = layer.add(30, 40, "B", "cafe", "#112233", 24);

            assertNotEquals(a.id(), b.id());
            assertEquals("B", b.label());
            assertSame(a.style(), b.style());
        }

        @Test
        @DisplayName("filters by bounding box and returns immutable snapshots")
        void bounds() {
            var layer = new MapLayer(new MarkerStyleFactory());
            layer.add(10, 10, "in", "cafe", "#112233", 24);
            layer.add(50, 50, "out", "cafe", "#112233", 24);

            assertEquals(List.of("in"), layer.inBounds(0, 0, 20, 20).stream().map(Marker::label).toList());
            assertThrows(UnsupportedOperationException.class, () -> layer.markers().clear());
        }

        @Test
        @DisplayName("rejects out-of-range coordinates and null collaborators")
        void validation() {
            var layer = new MapLayer(new MarkerStyleFactory());
            assertThrows(IllegalArgumentException.class, () -> layer.add(91, 0, "x", "c", "#000000", 1));
            assertThrows(IllegalArgumentException.class, () -> layer.add(0, 181, "x", "c", "#000000", 1));
            assertThrows(NullPointerException.class, () -> new MapLayer(null));
        }
    }
}
