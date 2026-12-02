package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("Abstract Factory pattern: cloud kits")
class CloudKitTest {

    @Nested
    @DisplayName("product family consistency")
    class Family {

        @ParameterizedTest
        @EnumSource(CloudProvider.class)
        @DisplayName("storage and queue from one kit belong to the same provider")
        void sameFamily(CloudProvider provider) {
            CloudKit kit = CloudKits.forProvider(provider);
            assertEquals(provider, kit.provider());
            assertEquals(provider, kit.createStorage("my-bucket").provider());
            assertEquals(provider, kit.createQueue("my-queue").provider());
        }

        @Test
        @DisplayName("each kit applies its own vendor rules")
        void vendorRules() {
            CloudKit aws = new AwsCloudKit();
            CloudKit gcp = new GcpCloudKit();
            assertThrows(IllegalArgumentException.class, () -> aws.createStorage("with_underscore"));
            assertEquals("with_underscore", gcp.createStorage("with_underscore").name());
            assertThrows(IllegalArgumentException.class, () -> gcp.createQueue("1starts-with-digit"));
            assertEquals("1starts-with-digit", aws.createQueue("1starts-with-digit").name());
        }

        @Test
        @DisplayName("limits differ between families")
        void limits() {
            MessageQueue sqs = new AwsCloudKit().createQueue("q");
            MessageQueue pubsub = new GcpCloudKit().createQueue("queue");
            String big = "x".repeat(300 * 1024);
            assertThrows(IllegalArgumentException.class, () -> sqs.publish(big));
            pubsub.publish(big);
            assertEquals(big, pubsub.poll().orElseThrow());
        }
    }

    @Nested
    @DisplayName("products")
    class Products {

        @Test
        @DisplayName("storage round-trips and defends against caller mutation")
        void storage() {
            ObjectStorage s = new AwsCloudKit().createStorage("bucket-1");
            byte[] data = {1, 2, 3};
            s.put("k", data);
            data[0] = 9;
            assertArrayEquals(new byte[] {1, 2, 3}, s.get("k").orElseThrow());
            assertTrue(s.get("missing").isEmpty());
        }

        @Test
        @DisplayName("queue is FIFO and empty poll returns empty")
        void queue() {
            MessageQueue q = new GcpCloudKit().createQueue("events");
            q.publish("a");
            q.publish("b");
            assertEquals("a", q.poll().orElseThrow());
            assertEquals("b", q.poll().orElseThrow());
            assertTrue(q.poll().isEmpty());
        }

        @Test
        @DisplayName("null and blank inputs are rejected")
        void validation() {
            CloudKit kit = new AwsCloudKit();
            assertThrows(NullPointerException.class, () -> kit.createStorage(null));
            assertThrows(NullPointerException.class, () -> kit.createQueue(null));
            ObjectStorage s = kit.createStorage("bucket-1");
            assertThrows(NullPointerException.class, () -> s.put("k", null));
            assertThrows(IllegalArgumentException.class, () -> s.put(" ", new byte[0]));
            assertThrows(NullPointerException.class, () -> CloudKits.forProvider(null));
        }
    }

    @Nested
    @DisplayName("client depends only on abstractions")
    class Client {

        @ParameterizedTest
        @EnumSource(CloudProvider.class)
        @DisplayName("DocumentArchiver behaves identically on every provider")
        void archiver(CloudProvider provider) {
            DocumentArchiver archiver = new DocumentArchiver(CloudKits.forProvider(provider), "docs-bucket", "doc-events");
            archiver.archive("d1", "hello");
            assertEquals(provider, archiver.provider());
            assertEquals("hello", archiver.read("d1").orElseThrow());
            assertEquals("archived:d1", archiver.nextEvent().orElseThrow());
            assertTrue(archiver.nextEvent().isEmpty());
            assertTrue(archiver.read("other").isEmpty());
        }

        @Test
        @DisplayName("archiver rejects a null kit and invalid resource names")
        void invalid() {
            assertThrows(NullPointerException.class, () -> new DocumentArchiver(null, "b", "q"));
            assertThrows(IllegalArgumentException.class,
                    () -> new DocumentArchiver(new AwsCloudKit(), "X", "q"));
        }
    }
}
