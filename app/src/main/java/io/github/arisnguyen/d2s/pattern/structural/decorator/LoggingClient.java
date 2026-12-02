package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Concrete Decorator: logs each call and its outcome to an injected sink (no direct printing).
 * Headers are deliberately not logged so credentials never reach the logs.
 */
public final class LoggingClient extends ApiClientDecorator {

    private final Consumer<String> log;

    public LoggingClient(ApiClient delegate, Consumer<String> log) {
        super(delegate);
        this.log = Objects.requireNonNull(log, "log must not be null");
    }

    @Override
    public ApiResponse send(ApiRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String call = request.method() + " " + request.url();
        try {
            ApiResponse response = delegate().send(request);
            log.accept(call + " -> " + response.status());
            return response;
        } catch (RuntimeException e) {
            log.accept(call + " failed: " + e.getMessage());
            throw e;
        }
    }
}
