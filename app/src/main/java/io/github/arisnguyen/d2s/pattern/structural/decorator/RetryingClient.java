package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Concrete Decorator: retries on {@link TransportException} and 5xx responses with exponential
 * backoff. 4xx responses are returned immediately because repeating a bad request cannot help.
 *
 * <p>Only wrap idempotent requests: a retried POST may be applied twice. Sleeping is delegated to
 * an injected {@code Consumer<Duration>} so tests and callers control it.
 */
public final class RetryingClient extends ApiClientDecorator {

    private final int maxAttempts;
    private final Duration initialBackoff;
    private final Consumer<Duration> sleeper;

    public RetryingClient(ApiClient delegate, int maxAttempts, Duration initialBackoff, Consumer<Duration> sleeper) {
        super(delegate);
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1 but was " + maxAttempts);
        }
        this.maxAttempts = maxAttempts;
        this.initialBackoff = Objects.requireNonNull(initialBackoff, "initialBackoff must not be null");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper must not be null");
    }

    @Override
    public ApiResponse send(ApiRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        Duration backoff = initialBackoff;
        for (int attempt = 1; ; attempt++) {
            try {
                ApiResponse response = delegate().send(request);
                if (!response.isServerError() || attempt == maxAttempts) {
                    return response;
                }
            } catch (TransportException e) {
                if (attempt == maxAttempts) {
                    throw e;
                }
            }
            sleeper.accept(backoff);
            backoff = backoff.multipliedBy(2);
        }
    }
}
