package io.github.arisnguyen.d2s.pattern.behavioral.chain;

/** Rejects callers exceeding a per-minute request budget. */
public final class RateLimitHandler implements OrderValidationHandler {

    static final String CODE = "RATE_LIMITED";
    private final int maxRequestsPerMinute;

    public RateLimitHandler(int maxRequestsPerMinute) {
        if (maxRequestsPerMinute <= 0) {
            throw new IllegalArgumentException("maxRequestsPerMinute must be positive");
        }
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    @Override
    public ValidationResult handle(OrderRequest request, ValidationChain next) {
        if (request.requestsInLastMinute() > maxRequestsPerMinute) {
            return ValidationResult.rejected(CODE,
                    "Rate limit exceeded: Too many requests (" + request.requestsInLastMinute() + "/min)");
        }
        return next.proceed(request);
    }
}
