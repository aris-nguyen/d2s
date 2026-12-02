package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Shared in-memory behaviour for the simulated queue products; subclasses add vendor rules. */
abstract class InMemoryQueue implements MessageQueue {

    private final String name;
    private final CloudProvider provider;
    private final ConcurrentLinkedQueue<String> messages = new ConcurrentLinkedQueue<>();

    InMemoryQueue(String name, CloudProvider provider) {
        this.name = name;
        this.provider = provider;
    }

    /** Vendor-specific limit on message size in characters. */
    abstract int maxMessageSize();

    @Override
    public final void publish(String message) {
        Objects.requireNonNull(message, "message must not be null");
        CloudKit.check(message.length() <= maxMessageSize(),
                provider + " message exceeds " + maxMessageSize() + " characters");
        messages.add(message);
    }

    @Override
    public final Optional<String> poll() {
        return Optional.ofNullable(messages.poll());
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
