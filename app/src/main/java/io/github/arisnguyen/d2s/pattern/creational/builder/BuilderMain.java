package io.github.arisnguyen.d2s.pattern.creational.builder;

import java.time.Duration;

/** Demo: building validated, immutable HTTP requests. */
public final class BuilderMain {

    private BuilderMain() {
    }

    public static void main(String[] args) {
        ApiRequest search = ApiRequest.builder(HttpMethod.GET, "https://api.example.com/v1/orders")
                .queryParam("status", "OPEN")
                .queryParam("limit", "50")
                .timeout(Duration.ofSeconds(5))
                .build();
        System.out.println(search);

        ApiRequest create = ApiRequests.postJson("https://api.example.com/v1/orders", "{\"sku\":\"A1\"}", "t0ken")
                .build();
        System.out.println(create + " headers=" + create.headers());

        try {
            ApiRequest.builder(HttpMethod.GET, "https://api.example.com").body("oops").build();
        } catch (InvalidRequestException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}
