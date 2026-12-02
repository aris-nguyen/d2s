package io.github.arisnguyen.d2s.pattern.structural.proxy;

/** The caller is not allowed to access the requested resource. */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
