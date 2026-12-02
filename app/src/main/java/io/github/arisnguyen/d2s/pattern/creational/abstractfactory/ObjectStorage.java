package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.Optional;

/** Abstract product A: a named bucket of binary objects, independent of the cloud vendor. */
public interface ObjectStorage {

    /** Stores (or overwrites) an object. */
    void put(String key, byte[] content);

    /** Returns a copy of the stored object, if present. */
    Optional<byte[]> get(String key);

    /** Name of the bucket/container. */
    String name();

    /** Vendor that backs this storage. */
    CloudProvider provider();
}
