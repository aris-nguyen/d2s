package io.github.arisnguyen.d2s.pattern.behavioral.chain;

/** Rejects requests without a well-formed {@code Bearer} token. */
public final class AuthenticationHandler implements OrderValidationHandler {

    static final String CODE = "AUTH_FAILED";
    private static final String PREFIX = "Bearer ";

    @Override
    public ValidationResult handle(OrderRequest request, ValidationChain next) {
        String token = request.bearerToken();
        if (token == null || !token.startsWith(PREFIX) || token.length() == PREFIX.length()) {
            return ValidationResult.rejected(CODE, "Authentication failed: Missing or invalid token");
        }
        return next.proceed(request);
    }
}
