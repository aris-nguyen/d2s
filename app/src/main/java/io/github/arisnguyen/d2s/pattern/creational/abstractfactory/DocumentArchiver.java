package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;

/**
 * Client: archives documents and announces them on a queue. Knows only the abstractions, so it
 * runs unchanged on any {@link CloudKit}.
 */
public final class DocumentArchiver {

    private final ObjectStorage storage;
    private final MessageQueue events;

    public DocumentArchiver(CloudKit kit, String bucketName, String queueName) {
        Objects.requireNonNull(kit, "kit must not be null");
        this.storage = kit.createStorage(bucketName);
        this.events = kit.createQueue(queueName);
    }

    /** Stores the document and publishes an {@code archived:<id>} event. */
    public void archive(String documentId, String content) {
        Objects.requireNonNull(documentId, "documentId must not be null");
        Objects.requireNonNull(content, "content must not be null");
        storage.put(documentId, content.getBytes(StandardCharsets.UTF_8));
        events.publish("archived:" + documentId);
    }

    /** Reads a previously archived document. */
    public Optional<String> read(String documentId) {
        return storage.get(documentId).map(b -> new String(b, StandardCharsets.UTF_8));
    }

    /** Takes the next archive event, if any. */
    public Optional<String> nextEvent() {
        return events.poll();
    }

    /** Vendor in use (storage and queue always agree). */
    public CloudProvider provider() {
        return storage.provider();
    }
}
