package io.github.arisnguyen.d2s.pattern.structural.decorator;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/** Demo: a flaky transport wrapped by auth, logging and retry middleware. */
public class DecoratorMain {
    public static void main(String[] args) {
        var calls = new AtomicInteger();
        ApiClient flakyTransport = request -> calls.incrementAndGet() < 3
                ? new ApiResponse(503, "unavailable")
                : new ApiResponse(200, "{\"ok\":true}");

        ApiClient client = new RetryingClient(
                new LoggingClient(new AuthHeaderClient(flakyTransport, () -> "secret-token"), System.out::println),
                5, Duration.ofMillis(100), d -> { /* skip sleeping in the demo */ });

        System.out.println(client.send(ApiRequest.get("https://api.example.com/orders")));
    }
}
