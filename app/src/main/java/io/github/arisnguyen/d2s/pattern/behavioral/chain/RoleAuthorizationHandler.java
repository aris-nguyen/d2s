package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.Objects;
import java.util.Set;

/** Allows only callers whose role is in the permitted set. */
public final class RoleAuthorizationHandler implements OrderValidationHandler {

    static final String CODE = "FORBIDDEN";
    private final Set<OrderRequest.Role> permitted;

    public RoleAuthorizationHandler(Set<OrderRequest.Role> permitted) {
        this.permitted = Set.copyOf(Objects.requireNonNull(permitted, "permitted"));
    }

    @Override
    public ValidationResult handle(OrderRequest request, ValidationChain next) {
        if (!permitted.contains(request.role())) {
            return ValidationResult.rejected(CODE,
                    "Authorization failed: Role " + request.role() + " is not permitted to place orders");
        }
        return next.proceed(request);
    }
}
