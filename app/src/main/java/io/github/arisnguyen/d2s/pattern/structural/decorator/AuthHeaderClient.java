package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Concrete Decorator: adds {@code Authorization: Bearer <token>}. The token is read from a
 * supplier on every call so rotated tokens are picked up without rebuilding the stack.
 */
public final class AuthHeaderClient extends ApiClientDecorator {

    private final Supplier<String> tokenSupplier;

    public AuthHeaderClient(ApiClient delegate, Supplier<String> tokenSupplier) {
        super(delegate);
        this.tokenSupplier = Objects.requireNonNull(tokenSupplier, "tokenSupplier must not be null");
    }

    @Override
    public ApiResponse send(ApiRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String token = tokenSupplier.get();
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("No auth token available");
        }
        return delegate().send(request.withHeader("Authorization", "Bearer " + token));
    }
}
