package io.github.arisnguyen.d2s.pattern.structural.decorator;

/** Unchecked failure to obtain any response (connection reset, timeout...). */
public class TransportException extends RuntimeException {

    public TransportException(String message) {
        super(message);
    }
}
