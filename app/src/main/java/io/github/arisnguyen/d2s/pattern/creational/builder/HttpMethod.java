package io.github.arisnguyen.d2s.pattern.creational.builder;

/** HTTP verbs supported by {@link ApiRequest}, with whether a request body is allowed. */
public enum HttpMethod {
    GET(false),
    DELETE(false),
    POST(true),
    PUT(true),
    PATCH(true);

    private final boolean bodyAllowed;

    HttpMethod(boolean bodyAllowed) {
        this.bodyAllowed = bodyAllowed;
    }

    /** Returns whether requests with this method may carry a body. */
    public boolean bodyAllowed() {
        return bodyAllowed;
    }
}
