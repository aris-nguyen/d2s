package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

/** Thrown when a notification violates the rules of the channel it is sent through. */
public final class InvalidNotificationException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public InvalidNotificationException(String message) {
        super(message);
    }
}
