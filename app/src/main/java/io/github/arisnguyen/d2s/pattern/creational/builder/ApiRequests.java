package io.github.arisnguyen.d2s.pattern.creational.builder;

import java.util.Objects;

/**
 * Director: canned recipes that drive an {@link ApiRequest.Builder} for common request shapes.
 *
 * <p><b>Problem solved:</b> call sites repeatedly set the same headers; centralising the recipe
 * keeps them consistent. Each method returns a builder so callers can still customise before
 * calling {@code build()}.
 *
 * <p><b>When not to use:</b> if a recipe is used once, configure the builder inline.
 */
public final class ApiRequests {

    private ApiRequests() {
    }

    /** A GET that accepts JSON. */
    public static ApiRequest.Builder getJson(String uri) {
        return ApiRequest.builder(HttpMethod.GET, uri).header("Accept", "application/json");
    }

    /** A POST with a JSON body, bearer authentication and JSON response. */
    public static ApiRequest.Builder postJson(String uri, String json, String bearerToken) {
        Objects.requireNonNull(bearerToken, "bearerToken must not be null");
        return ApiRequest.builder(HttpMethod.POST, uri)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + bearerToken)
                .body(json);
    }
}
