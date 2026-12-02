package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable HTTP-like request. Decorators derive modified copies via {@link #withHeader}.
 *
 * @param method  HTTP verb, e.g. {@code GET}
 * @param url     target URL
 * @param headers header map (copied, unmodifiable)
 * @param body    request body, empty when none
 */
public record ApiRequest(String method, String url, Map<String, String> headers, String body) {

    public ApiRequest {
        Objects.requireNonNull(method, "method must not be null");
        Objects.requireNonNull(url, "url must not be null");
        Objects.requireNonNull(body, "body must not be null");
        headers = Map.copyOf(Objects.requireNonNull(headers, "headers must not be null"));
    }

    public static ApiRequest get(String url) {
        return new ApiRequest("GET", url, Map.of(), "");
    }

    /** Returns a copy with the header set, replacing any previous value. */
    public ApiRequest withHeader(String name, String value) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(value, "value must not be null");
        var copy = new LinkedHashMap<>(headers);
        copy.put(name, value);
        return new ApiRequest(method, url, copy, body);
    }
}
