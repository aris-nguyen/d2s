package io.github.arisnguyen.d2s.pattern.structural.decorator;

/**
 * Component: sends an {@link ApiRequest} and returns the {@link ApiResponse}.
 *
 * <p><b>Problem solved (Decorator):</b> cross-cutting HTTP concerns (authentication, retries,
 * logging...) must be combinable per call site without a subclass for every combination and without
 * touching the transport. Each concern wraps another {@code ApiClient} and itself is an
 * {@code ApiClient}, so middleware stacks are assembled at runtime, like
 * {@code new RetryingClient(new LoggingClient(new AuthHeaderClient(transport, ...)), ...)}.
 *
 * <p><b>Participants:</b> {@code ApiClient} (Component), any transport such as a lambda or a real
 * HTTP client (Concrete Component), {@link ApiClientDecorator} (Decorator base),
 * {@link AuthHeaderClient}, {@link RetryingClient}, {@link LoggingClient} (Concrete Decorators).
 *
 * <p><b>When not to use:</b> order-sensitive stacks are easy to get wrong (logging outside retry
 * logs once, inside logs every attempt); if you need a fixed, always-identical pipeline or
 * interception with shared mutable state, a dedicated interceptor chain or a single class may be
 * clearer.
 */
@FunctionalInterface
public interface ApiClient {

    /**
     * @param request the request to send, never {@code null}
     * @return the response, never {@code null}
     * @throws TransportException if no response could be obtained (I/O failure, timeout)
     */
    ApiResponse send(ApiRequest request);
}
