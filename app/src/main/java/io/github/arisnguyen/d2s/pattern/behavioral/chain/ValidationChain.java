package io.github.arisnguyen.d2s.pattern.behavioral.chain;

/** Handle given to a handler to continue with the remaining links. */
@FunctionalInterface
public interface ValidationChain {

    ValidationResult proceed(OrderRequest request);
}
