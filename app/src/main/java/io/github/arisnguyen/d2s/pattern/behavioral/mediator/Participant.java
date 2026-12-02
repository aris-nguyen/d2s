package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

/** Colleague role: something that has a unique name in a room and can receive messages. */
public interface Participant {

    /** @return unique name within a room */
    String name();

    /** Called by the mediator to deliver a message. */
    void receive(ChatMessage message);
}
