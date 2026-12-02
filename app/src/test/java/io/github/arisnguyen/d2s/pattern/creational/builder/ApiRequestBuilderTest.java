package io.github.arisnguyen.d2s.pattern.creational.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Builder pattern: ApiRequest")
class ApiRequestBuilderTest {

    private static final String URL = "https://api.example.com/v1/items";

    @Nested
    @DisplayName("building")
    class Building {

        @Test
        @DisplayName("minimal request gets defaults")
        void minimal() {
            ApiRequest r = ApiRequest.builder(HttpMethod.GET, URL).build();
            assertEquals(HttpMethod.GET, r.method());
            assertEquals(Duration.ofSeconds(30), r.timeout());
            assertTrue(r.body().isEmpty());
            assertTrue(r.headers().isEmpty());
        }

        @Test
        @DisplayName("fluent configuration is reflected in the product")
        void full() {
            ApiRequest r = ApiRequest.builder(HttpMethod.POST, URL)
                    .header("content-type", "text/plain")
                    .queryParam("a", "1")
                    .queryParam("b", "2")
                    .body("hi")
                    .timeout(Duration.ofSeconds(2))
                    .build();
            assertEquals("text/plain", r.headers().get("Content-Type"));
            assertEquals(URL + "?a=1&b=2", r.fullUrl());
            assertEquals("hi", r.body().orElseThrow());
            assertEquals("POST " + URL + "?a=1&b=2", r.toString());
        }
    }

    @Nested
    @DisplayName("validation in build()")
    class Validation {

        @Test
        @DisplayName("rejects null method and URI")
        void nulls() {
            assertThrows(NullPointerException.class, () -> ApiRequest.builder(null, URL));
            assertThrows(NullPointerException.class, () -> ApiRequest.builder(HttpMethod.GET, null));
        }

        @Test
        @DisplayName("rejects malformed, non-http and host-less URIs")
        void badUris() {
            assertThrows(InvalidRequestException.class, () -> ApiRequest.builder(HttpMethod.GET, "not a uri"));
            assertThrows(InvalidRequestException.class,
                    () -> ApiRequest.builder(HttpMethod.GET, "ftp://host/file").build());
            assertThrows(InvalidRequestException.class, () -> ApiRequest.builder(HttpMethod.GET, "/relative").build());
            assertThrows(InvalidRequestException.class, () -> ApiRequest.builder(HttpMethod.GET, "http:///x").build());
        }

        @Test
        @DisplayName("rejects a body on GET and a body without Content-Type")
        void bodyRules() {
            assertThrows(InvalidRequestException.class,
                    () -> ApiRequest.builder(HttpMethod.GET, URL).header("Content-Type", "x").body("b").build());
            assertThrows(InvalidRequestException.class, () -> ApiRequest.builder(HttpMethod.POST, URL).body("b").build());
        }

        @Test
        @DisplayName("rejects non-positive timeouts and blank names")
        void misc() {
            assertThrows(InvalidRequestException.class,
                    () -> ApiRequest.builder(HttpMethod.GET, URL).timeout(Duration.ZERO).build());
            assertThrows(InvalidRequestException.class, () -> ApiRequest.builder(HttpMethod.GET, URL).header(" ", "v"));
            assertThrows(NullPointerException.class, () -> ApiRequest.builder(HttpMethod.GET, URL).queryParam("a", null));
        }
    }

    @Nested
    @DisplayName("immutability")
    class Immutability {

        @Test
        @DisplayName("built request does not change when the builder is reused")
        void builderReuse() {
            ApiRequest.Builder b = ApiRequest.builder(HttpMethod.GET, URL).queryParam("a", "1");
            ApiRequest first = b.build();
            b.queryParam("b", "2");
            assertEquals(1, first.queryParams().size());
        }

        @Test
        @DisplayName("exposed maps are read-only")
        void readOnly() {
            ApiRequest r = ApiRequest.builder(HttpMethod.GET, URL).build();
            assertThrows(UnsupportedOperationException.class, () -> r.headers().put("a", "b"));
            assertThrows(UnsupportedOperationException.class, () -> r.queryParams().put("a", "b"));
        }

        @Test
        @DisplayName("toBuilder derives a modified copy and leaves the original intact")
        void toBuilder() {
            ApiRequest original = ApiRequest.builder(HttpMethod.GET, URL).queryParam("a", "1").build();
            ApiRequest copy = original.toBuilder().queryParam("b", "2").build();
            assertEquals(1, original.queryParams().size());
            assertEquals(2, copy.queryParams().size());
        }
    }

    @Nested
    @DisplayName("ApiRequests director")
    class Director {

        @Test
        @DisplayName("postJson sets JSON and auth headers and stays customisable")
        void postJson() {
            ApiRequest r = ApiRequests.postJson(URL, "{}", "tok").timeout(Duration.ofSeconds(1)).build();
            assertEquals("Bearer tok", r.headers().get("authorization"));
            assertEquals("application/json", r.headers().get("Content-Type"));
            assertEquals(Duration.ofSeconds(1), r.timeout());
        }

        @Test
        @DisplayName("getJson accepts JSON")
        void getJson() {
            assertEquals("application/json", ApiRequests.getJson(URL).build().headers().get("Accept"));
        }
    }
}
