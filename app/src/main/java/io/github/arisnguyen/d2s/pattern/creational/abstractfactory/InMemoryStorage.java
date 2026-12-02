package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Shared in-memory behaviour for the simulated storage products; subclasses add vendor rules. */
abstract class InMemoryStorage implements ObjectStorage {

    private final String name;
    private final CloudProvider provider;
    private final Map<String, byte[]> objects = new ConcurrentHashMap<>();

    InMemoryStorage(String name, CloudProvider provider) {
        this.name = name;
        this.provider = provider;
    }

    /** Vendor-specific limit on object size in bytes. */
    abstract long maxObjectSize();

    @Override
    public final void put(String key, byte[] content) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(content, "content must not be null");
        CloudKit.check(!key.isBlank(), "key must not be blank");
        CloudKit.check(content.length <= maxObjectSize(),
                provider + " object exceeds " + maxObjectSize() + " bytes");
        objects.put(key, content.clone());
    }

    @Override
    public final Optional<byte[]> get(String key) {
        return Optional.ofNullable(objects.get(Objects.requireNonNull(key, "key must not be null")))
                .map(byte[]::clone);
    }

    @Override
    public final String name() {
        return name;
    }

    @Override
    public final CloudProvider provider() {
        return provider;
    }
}
