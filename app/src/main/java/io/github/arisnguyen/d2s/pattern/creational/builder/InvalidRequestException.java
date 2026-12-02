package io.github.arisnguyen.d2s.pattern.creational.builder;

/** Thrown by {@link ApiRequest.Builder#build()} when the accumulated state is not a valid request. */
public final class InvalidRequestException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public InvalidRequestException(String message) {
        super(message);
    }
}
