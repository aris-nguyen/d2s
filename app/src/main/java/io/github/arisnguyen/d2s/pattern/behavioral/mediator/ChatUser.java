package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** A chat client: talks only to its {@link ChatMediator}, never to other users directly. */
public final class ChatUser implements Participant {

    private final String name;
    private final ChatMediator room;
    private final List<ChatMessage> inbox = new CopyOnWriteArrayList<>();

    public ChatUser(String name, ChatMediator room) {
        this.name = Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.room = Objects.requireNonNull(room, "room");
    }

    @Override
    public String name() {
        return name;
    }

    public void join() {
        room.join(this);
    }

    public void leave() {
        room.leave(this);
    }

    public void say(String text) {
        room.broadcast(this, text);
    }

    public void whisper(String recipientName, String text) {
        room.sendPrivate(this, recipientName, text);
    }

    @Override
    public void receive(ChatMessage message) {
        inbox.add(Objects.requireNonNull(message, "message"));
    }

    /** @return immutable snapshot of received messages, oldest first */
    public List<ChatMessage> inbox() {
        return List.copyOf(inbox);
    }

    /** @return texts of received messages, oldest first */
    public List<String> receivedTexts() {
        return inbox.stream().map(ChatMessage::text).toList();
    }
}
