package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

/** Demo of a chat room mediator with broadcast and private messages. */
public class MediatorMain {

    public static void main(String[] args) {
        ChatMediator room = new ChatRoomMediator();
        ChatUser alice = new ChatUser("Alice", room);
        ChatUser bob = new ChatUser("Bob", room);
        ChatUser charlie = new ChatUser("Charlie", room);
        alice.join();
        bob.join();
        charlie.join();

        alice.say("Hello everyone!");
        bob.whisper("Alice", "Hi Alice, psst");
        charlie.leave();
        alice.say("Charlie left");

        System.out.println("Alice received: " + alice.receivedTexts());
        System.out.println("Bob received: " + bob.receivedTexts());
        System.out.println("Charlie received: " + charlie.receivedTexts());
    }
}
