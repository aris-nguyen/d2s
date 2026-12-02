package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Immutable, ordered chain of {@link OrderValidationHandler}s; safe to share between threads. */
public final class OrderValidationPipeline {

    private final List<OrderValidationHandler> handlers;

    private OrderValidationPipeline(List<OrderValidationHandler> handlers) {
        this.handlers = List.copyOf(handlers);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Runs the chain and returns the first rejection, or {@code Passed} if none. */
    public ValidationResult validate(OrderRequest request) {
        Objects.requireNonNull(request, "request");
        return link(0).proceed(request);
    }

    /** Like {@link #validate} but throws {@link ValidationException} on rejection. */
    public void validateOrThrow(OrderRequest request) {
        if (validate(request) instanceof ValidationResult.Rejected r) {
            throw new ValidationException(r.code(), r.message());
        }
    }

    private ValidationChain link(int index) {
        if (index == handlers.size()) {
            return request -> ValidationResult.passed();
        }
        OrderValidationHandler handler = handlers.get(index);
        return request -> handler.handle(request, link(index + 1));
    }

    /** Fluent builder; handlers run in the order added. */
    public static final class Builder {
        private final List<OrderValidationHandler> handlers = new ArrayList<>();

        public Builder add(OrderValidationHandler handler) {
            handlers.add(Objects.requireNonNull(handler, "handler"));
            return this;
        }

        public OrderValidationPipeline build() {
            if (handlers.isEmpty()) {
                throw new IllegalStateException("A pipeline needs at least one handler");
            }
            return new OrderValidationPipeline(handlers);
        }
    }
}
