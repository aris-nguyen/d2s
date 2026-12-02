package io.github.arisnguyen.d2s.pattern.creational.abstractfactory;

import java.util.Optional;

/** Abstract product B: a FIFO queue of text messages, independent of the cloud vendor. */
public interface MessageQueue {

    /** Enqueues a message. */
    void publish(String message);

    /** Removes and returns the oldest message, if any. */
    Optional<String> poll();

    /** Name of the queue/topic. */
    String name();

    /** Vendor that backs this queue. */
    CloudProvider provider();
}
