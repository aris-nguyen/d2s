package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.util.Objects;

/**
 * Decorator base: holds the wrapped {@link ApiClient}. Concrete decorators override
 * {@link #send(ApiRequest)} and call {@link #delegate()} to continue the chain.
 */
public abstract class ApiClientDecorator implements ApiClient {

    private final ApiClient delegate;

    protected ApiClientDecorator(ApiClient delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
    }

    protected final ApiClient delegate() {
        return delegate;
    }
}
