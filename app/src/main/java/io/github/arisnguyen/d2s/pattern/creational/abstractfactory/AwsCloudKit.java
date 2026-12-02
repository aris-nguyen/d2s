package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.regex.Pattern;

/** Concrete factory for the AWS family: S3-style buckets and SQS-style queues. */
public final class AwsCloudKit implements CloudKit {

    private static final Pattern BUCKET = Pattern.compile("^[a-z0-9][a-z0-9-]{1,61}[a-z0-9]$");
    private static final Pattern QUEUE = Pattern.compile("^[A-Za-z0-9_-]{1,80}$");

    @Override
    public ObjectStorage createStorage(String name) {
        CloudKit.check(BUCKET.matcher(CloudKit.nonNull(name)).matches(),
                "S3 bucket names are 3-63 chars of lowercase letters, digits and hyphens: " + name);
        return new S3Bucket(name);
    }

    @Override
    public MessageQueue createQueue(String name) {
        CloudKit.check(QUEUE.matcher(CloudKit.nonNull(name)).matches(),
                "SQS queue names are 1-80 chars of letters, digits, hyphens and underscores: " + name);
        return new SqsQueue(name);
    }

    @Override
    public CloudProvider provider() {
        return CloudProvider.AWS;
    }

    private static final class S3Bucket extends InMemoryStorage {
        S3Bucket(String name) {
            super(name, CloudProvider.AWS);
        }

        @Override
        long maxObjectSize() {
            return 5L * 1024 * 1024; // simulated limit
        }
    }

    private static final class SqsQueue extends InMemoryQueue {
        SqsQueue(String name) {
            super(name, CloudProvider.AWS);
        }

        @Override
        int maxMessageSize() {
            return 256 * 1024;
        }
    }
}
