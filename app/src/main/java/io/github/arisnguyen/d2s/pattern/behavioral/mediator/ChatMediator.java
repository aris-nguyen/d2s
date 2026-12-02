package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

public interface ChatMediator {
    void sendMessage(User sender, String message);

    void addUser(User user);
}
