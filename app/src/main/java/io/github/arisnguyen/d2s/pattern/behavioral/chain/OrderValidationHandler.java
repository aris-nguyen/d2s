package io.github.arisnguyen.d2s.pattern.behavioral.chain;

/**
 * One link of the order validation chain (servlet-filter style).
 *
 * <p><b>Problem:</b> order validation consists of many independent checks (authentication,
 * authorization, throttling, cart, stock) whose set and order change per channel; hard-wiring
 * them in one method creates a long, untestable if-cascade.
 *
 * <p><b>Participants:</b> handler (this interface), {@link ValidationChain} (handle to the rest of
 * the chain), concrete handlers, {@link OrderValidationPipeline} (immutable assembly and client
 * entry point).
 *
 * <p><b>Do not use</b> when every check must always run and all failures must be reported
 * together (use a plain list of validators), or when the order is fixed and trivial.
 *
 * <p>A handler either short-circuits by returning a {@link ValidationResult.Rejected}, or
 * delegates with {@code next.proceed(request)}.
 */
@FunctionalInterface
public interface OrderValidationHandler {

    ValidationResult handle(OrderRequest request, ValidationChain next);
}
