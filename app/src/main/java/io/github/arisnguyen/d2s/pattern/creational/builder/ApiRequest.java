package io.github.arisnguyen.d2s.pattern.creational.builder;

import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Immutable description of an outbound HTTP call.
 *
 * <p><b>Problem solved:</b> a request has two required parts (method, URI) and many optional ones
 * (headers, query parameters, body, timeout). A telescoping constructor would be unreadable and a
 * mutable bean could be sent half-configured. The {@link Builder} collects parts step by step and
 * enforces every cross-field invariant once, in {@link Builder#build()}, so an {@code ApiRequest}
 * that exists is always valid and never changes.
 *
 * <p><b>Participants:</b> {@code ApiRequest} is the product (immutable, private constructor);
 * {@link Builder} is the builder; {@link HttpMethod} and {@link InvalidRequestException} support
 * it. {@link ApiRequests} acts as an optional director that encodes common recipes.
 *
 * <p><b>When not to use:</b> for objects with only a few fields, prefer a record or constructor.
 * Builders add code and an intermediate mutable object, which is only worthwhile when there are
 * many optional parameters or non-trivial validation.
 */
public final class ApiRequest {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final HttpMethod method;
    private final URI uri;
    private final Map<String, String> headers;
    private final Map<String, String> queryParams;
    private final String body;
    private final Duration timeout;

    private ApiRequest(Builder b) {
        this.method = b.method;
        this.uri = b.uri;
        Map<String, String> copy = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        copy.putAll(b.headers);
        this.headers = Collections.unmodifiableMap(copy);
        this.queryParams = Collections.unmodifiableMap(new LinkedHashMap<>(b.queryParams));
        this.body = b.body;
        this.timeout = b.timeout;
    }

    /** Starts a builder for the two mandatory parts of every request. */
    public static Builder builder(HttpMethod method, String uri) {
        return new Builder(method, uri);
    }

    public HttpMethod method() {
        return method;
    }

    public URI uri() {
        return uri;
    }

    /** Headers, keyed case-insensitively and read-only. */
    public Map<String, String> headers() {
        return headers;
    }

    /** Query parameters in insertion order, read-only. */
    public Map<String, String> queryParams() {
        return queryParams;
    }

    public Optional<String> body() {
        return Optional.ofNullable(body);
    }

    public Duration timeout() {
        return timeout;
    }

    /** Returns a builder pre-filled with this request, for deriving a modified copy. */
    public Builder toBuilder() {
        Builder b = new Builder(method, uri.toString());
        b.headers.putAll(headers);
        b.queryParams.putAll(queryParams);
        b.body = body;
        b.timeout = timeout;
        return b;
    }

    /** Renders the request URI including the query string. */
    public String fullUrl() {
        if (queryParams.isEmpty()) {
            return uri.toString();
        }
        StringBuilder sb = new StringBuilder(uri.toString()).append('?');
        queryParams.forEach((k, v) -> sb.append(k).append('=').append(v).append('&'));
        sb.setLength(sb.length() - 1);
        return sb.toString();
    }

    @Override
    public String toString() {
        return method + " " + fullUrl();
    }

    /** Mutable, single-use-per-product collector of request parts. Not thread-safe. */
    public static final class Builder {

        private final HttpMethod method;
        private final URI uri;
        private final Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        private final Map<String, String> queryParams = new LinkedHashMap<>();
        private String body;
        private Duration timeout = DEFAULT_TIMEOUT;

        private Builder(HttpMethod method, String uri) {
            this.method = Objects.requireNonNull(method, "method must not be null");
            Objects.requireNonNull(uri, "uri must not be null");
            try {
                this.uri = URI.create(uri);
            } catch (IllegalArgumentException e) {
                throw new InvalidRequestException("Malformed URI: " + uri);
            }
        }

        public Builder header(String name, String value) {
            requireText(name, "header name");
            headers.put(name, Objects.requireNonNull(value, "header value must not be null"));
            return this;
        }

        public Builder queryParam(String name, String value) {
            requireText(name, "query parameter name");
            queryParams.put(name, Objects.requireNonNull(value, "query parameter value must not be null"));
            return this;
        }

        public Builder body(String body) {
            this.body = Objects.requireNonNull(body, "body must not be null");
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = Objects.requireNonNull(timeout, "timeout must not be null");
            return this;
        }

        /**
         * Validates the collected state and creates the immutable request.
         *
         * @throws InvalidRequestException if any invariant is violated
         */
        public ApiRequest build() {
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                throw new InvalidRequestException("URI scheme must be http or https: " + uri);
            }
            if (uri.getHost() == null) {
                throw new InvalidRequestException("URI must have a host: " + uri);
            }
            if (timeout.isZero() || timeout.isNegative()) {
                throw new InvalidRequestException("Timeout must be positive: " + timeout);
            }
            if (body != null && !method.bodyAllowed()) {
                throw new InvalidRequestException(method + " requests must not have a body");
            }
            if (body != null && !headers.containsKey("Content-Type")) {
                throw new InvalidRequestException("A body requires a Content-Type header");
            }
            return new ApiRequest(this);
        }

        private static void requireText(String value, String what) {
            Objects.requireNonNull(value, what + " must not be null");
            if (value.isBlank()) {
                throw new InvalidRequestException(what + " must not be blank");
            }
        }
    }
}
