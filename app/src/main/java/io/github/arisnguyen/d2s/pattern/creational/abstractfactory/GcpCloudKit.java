package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.regex.Pattern;

/** Concrete factory for the GCP family: Cloud Storage-style buckets and Pub/Sub-style queues. */
public final class GcpCloudKit implements CloudKit {

    private static final Pattern BUCKET = Pattern.compile("^[a-z0-9][a-z0-9_.-]{1,61}[a-z0-9]$");
    private static final Pattern TOPIC = Pattern.compile("^[A-Za-z][A-Za-z0-9._~+%-]{2,254}$");

    @Override
    public ObjectStorage createStorage(String name) {
        CloudKit.check(BUCKET.matcher(CloudKit.nonNull(name)).matches(),
                "GCS bucket names are 3-63 chars of lowercase letters, digits, '-', '_' and '.': " + name);
        return new GcsBucket(name);
    }

    @Override
    public MessageQueue createQueue(String name) {
        CloudKit.check(TOPIC.matcher(CloudKit.nonNull(name)).matches(),
                "Pub/Sub names start with a letter and are 3-255 chars: " + name);
        return new PubSubTopic(name);
    }

    @Override
    public CloudProvider provider() {
        return CloudProvider.GCP;
    }

    private static final class GcsBucket extends InMemoryStorage {
        GcsBucket(String name) {
            super(name, CloudProvider.GCP);
        }

        @Override
        long maxObjectSize() {
            return 10L * 1024 * 1024; // simulated limit
        }
    }

    private static final class PubSubTopic extends InMemoryQueue {
        PubSubTopic(String name) {
            super(name, CloudProvider.GCP);
        }

        @Override
        int maxMessageSize() {
            return 1024 * 1024;
        }
    }
}
