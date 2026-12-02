package io.github.arisnguyen.d2s.pattern.behavioral.chain;

/** Rejects empty carts. */
public final class CartValidationHandler implements OrderValidationHandler {

    static final String CODE = "EMPTY_CART";

    @Override
    public ValidationResult handle(OrderRequest request, ValidationChain next) {
        if (request.lines().isEmpty()) {
            return ValidationResult.rejected(CODE, "Cart validation failed: Order cart cannot be empty");
        }
        return next.proceed(request);
    }
}
