package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Thread-safe chat room: owns membership and routing, stamps messages with an injected clock. */
public final class ChatRoomMediator implements ChatMediator {

    private final Clock clock;
    private final Map<String, Participant> members = new LinkedHashMap<>();

    public ChatRoomMediator() {
        this(Clock.systemUTC());
    }

    public ChatRoomMediator(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public synchronized void join(Participant participant) {
        Objects.requireNonNull(participant, "participant");
        if (members.putIfAbsent(participant.name(), participant) != null) {
            throw new IllegalStateException("Name already in use: " + participant.name());
        }
    }

    @Override
    public synchronized void leave(Participant participant) {
        Objects.requireNonNull(participant, "participant");
        members.remove(participant.name(), participant);
    }

    @Override
    public void broadcast(Participant sender, String text) {
        List<Participant> recipients;
        ChatMessage message;
        synchronized (this) {
            requireMember(sender);
            message = new ChatMessage(sender.name(), null, text, clock.instant());
            recipients = members.values().stream().filter(p -> p != sender).toList();
        }
        // deliver outside the lock so a slow participant cannot block the room
        recipients.forEach(p -> p.receive(message));
    }

    @Override
    public void sendPrivate(Participant sender, String recipientName, String text) {
        Objects.requireNonNull(recipientName, "recipientName");
        Participant recipient;
        ChatMessage message;
        synchronized (this) {
            requireMember(sender);
            recipient = members.get(recipientName);
            if (recipient == null || recipient == sender) {
                throw new IllegalArgumentException("Unknown recipient: " + recipientName);
            }
            message = new ChatMessage(sender.name(), recipientName, text, clock.instant());
        }
        recipient.receive(message);
    }

    @Override
    public synchronized Set<String> memberNames() {
        return Set.copyOf(members.keySet());
    }

    private void requireMember(Participant sender) {
        Objects.requireNonNull(sender, "sender");
        if (members.get(sender.name()) != sender) {
            throw new IllegalStateException(sender.name() + " is not in this room");
        }
    }
}
