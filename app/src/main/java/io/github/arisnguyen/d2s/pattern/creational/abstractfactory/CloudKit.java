package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.Objects;

/**
 * Abstract factory: produces a consistent family of cloud resources for one vendor.
 *
 * <p><b>Problem solved:</b> an application needs object storage and a message queue that work
 * together and follow one vendor's rules (naming, size limits). Creating them separately invites
 * mixing vendors (for example S3 with Pub/Sub). A {@code CloudKit} guarantees that everything it
 * creates belongs to the same family, and client code that depends only on this interface and the
 * product interfaces ({@link ObjectStorage}, {@link MessageQueue}) can switch vendors by swapping
 * one constructor argument.
 *
 * <p><b>Participants:</b> {@code CloudKit} (abstract factory); {@link AwsCloudKit} and
 * {@link GcpCloudKit} (concrete factories); {@link ObjectStorage} and {@link MessageQueue}
 * (abstract products); the package-private S3/SQS and GCS/Pub-Sub classes (concrete products,
 * deliberately invisible to clients); {@code CloudKits} selects a kit; {@code DocumentArchiver}
 * is a sample client.
 *
 * <p><b>When not to use:</b> when there is only one family or the products are not meant to be used
 * together. Adding a new product type (say, a cache) forces a change in every factory, so the
 * pattern suits stable product sets with varying families.
 */
public interface CloudKit {

    /**
     * Creates object storage.
     *
     * @throws IllegalArgumentException if {@code name} violates the vendor's naming rules
     */
    ObjectStorage createStorage(String name);

    /**
     * Creates a message queue.
     *
     * @throws IllegalArgumentException if {@code name} violates the vendor's naming rules
     */
    MessageQueue createQueue(String name);

    /** Vendor produced by this kit. */
    CloudProvider provider();

    /** Shared validation for implementations. */
    static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    /** Shared null check for implementations. */
    static String nonNull(String name) {
        return Objects.requireNonNull(name, "name must not be null");
    }
}
