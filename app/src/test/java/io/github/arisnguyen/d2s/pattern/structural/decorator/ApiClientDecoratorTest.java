package io.github.arisnguyen.d2s.pattern.structural.decorator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Decorator Pattern - HTTP client middleware")
class ApiClientDecoratorTest {

    private static final ApiRequest REQUEST = ApiRequest.get("https://api.example.com/x");

    @Nested
    @DisplayName("AuthHeaderClient")
    class Auth {
        @Test
        @DisplayName("adds a bearer token without mutating the original request")
        void addsHeader() {
            var seen = new ArrayList<ApiRequest>();
            ApiClient client = new AuthHeaderClient(r -> { seen.add(r); return new ApiResponse(200, ""); }, () -> "t0k");

            client.send(REQUEST);

            assertEquals("Bearer t0k", seen.get(0).headers().get("Authorization"));
            assertTrue(REQUEST.headers().isEmpty());
        }

        @Test
        @DisplayName("reads the token on every call so rotation is honoured")
        void rotation() {
            var tokens = new ArrayList<>(List.of("a", "b"));
            var seen = new ArrayList<String>();
            ApiClient client = new AuthHeaderClient(
                    r -> { seen.add(r.headers().get("Authorization")); return new ApiResponse(200, ""); },
                    () -> tokens.remove(0));

            client.send(REQUEST);
            client.send(REQUEST);

            assertEquals(List.of("Bearer a", "Bearer b"), seen);
        }

        @Test
        @DisplayName("fails fast when no token is available")
        void noToken() {
            ApiClient client = new AuthHeaderClient(r -> new ApiResponse(200, ""), () -> " ");
            assertThrows(IllegalStateException.class, () -> client.send(REQUEST));
        }
    }

    @Nested
    @DisplayName("RetryingClient")
    class Retry {
        @Test
        @DisplayName("retries 5xx with exponential backoff until success")
        void retriesServerErrors() {
            var attempts = new AtomicInteger();
            var sleeps = new ArrayList<Duration>();
            ApiClient client = new RetryingClient(
                    r -> attempts.incrementAndGet() < 3 ? new ApiResponse(503, "") : new ApiResponse(200, "ok"),
                    5, Duration.ofMillis(100), sleeps::add);

            assertEquals(200, client.send(REQUEST).status());
            assertEquals(3, attempts.get());
            assertEquals(List.of(Duration.ofMillis(100), Duration.ofMillis(200)), sleeps);
        }

        @Test
        @DisplayName("does not retry 4xx")
        void noRetryOnClientError() {
            var attempts = new AtomicInteger();
            ApiClient client = new RetryingClient(
                    r -> { attempts.incrementAndGet(); return new ApiResponse(404, ""); },
                    5, Duration.ZERO, d -> { });

            assertEquals(404, client.send(REQUEST).status());
            assertEquals(1, attempts.get());
        }

        @Test
        @DisplayName("rethrows transport failure after the last attempt")
        void exhausted() {
            var attempts = new AtomicInteger();
            ApiClient client = new RetryingClient(
                    r -> { attempts.incrementAndGet(); throw new TransportException("reset"); },
                    3, Duration.ZERO, d -> { });

            assertThrows(TransportException.class, () -> client.send(REQUEST));
            assertEquals(3, attempts.get());
        }

        @Test
        @DisplayName("returns the last 5xx response when attempts run out")
        void lastServerError() {
            ApiClient client = new RetryingClient(r -> new ApiResponse(500, "boom"), 2, Duration.ZERO, d -> { });
            assertEquals(500, client.send(REQUEST).status());
        }

        @Test
        @DisplayName("rejects fewer than one attempt")
        void invalidAttempts() {
            assertThrows(IllegalArgumentException.class,
                    () -> new RetryingClient(r -> null, 0, Duration.ZERO, d -> { }));
        }
    }

    @Nested
    @DisplayName("LoggingClient")
    class Logging {
        @Test
        @DisplayName("logs outcome and never logs headers")
        void logs() {
            var lines = new ArrayList<String>();
            ApiClient client = new LoggingClient(
                    new AuthHeaderClient(r -> new ApiResponse(201, ""), () -> "secret"), lines::add);

            client.send(REQUEST);

            assertEquals(List.of("GET https://api.example.com/x -> 201"), lines);
        }

        @Test
        @DisplayName("logs and rethrows failures")
        void logsFailure() {
            var lines = new ArrayList<String>();
            ApiClient client = new LoggingClient(r -> { throw new TransportException("timeout"); }, lines::add);

            assertThrows(TransportException.class, () -> client.send(REQUEST));
            assertEquals(List.of("GET https://api.example.com/x failed: timeout"), lines);
        }
    }

    @Nested
    @DisplayName("Composition order")
    class Composition {
        @Test
        @DisplayName("logging outside retry logs once; inside it logs every attempt")
        void order() {
            var outer = new ArrayList<String>();
            var inner = new ArrayList<String>();
            ApiClient flaky = new ApiClient() {
                int n;
                public ApiResponse send(ApiRequest r) { return n++ == 0 ? new ApiResponse(500, "") : new ApiResponse(200, ""); }
            };
            new LoggingClient(new RetryingClient(flaky, 3, Duration.ZERO, d -> { }), outer::add).send(REQUEST);

            ApiClient flaky2 = new ApiClient() {
                int n;
                public ApiResponse send(ApiRequest r) { return n++ == 0 ? new ApiResponse(500, "") : new ApiResponse(200, ""); }
            };
            new RetryingClient(new LoggingClient(flaky2, inner::add), 3, Duration.ZERO, d -> { }).send(REQUEST);

            assertEquals(1, outer.size());
            assertEquals(2, inner.size());
        }

        @Test
        @DisplayName("null collaborators and malformed values are rejected")
        void validation() {
            assertThrows(NullPointerException.class, () -> new LoggingClient(null, s -> { }));
            assertThrows(NullPointerException.class, () -> new AuthHeaderClient(r -> null, null));
            assertThrows(IllegalArgumentException.class, () -> new ApiResponse(99, ""));
            assertThrows(NullPointerException.class, () -> new ApiRequest("GET", "u", null, ""));
        }
    }
}
