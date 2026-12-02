# Builder

## 1. Real-world problem

An outbound HTTP call has two required parts (method, URI) and many optional ones (headers, query parameters, body, timeout). A telescoping constructor such as `new Request(GET, uri, null, null, null, 5s)` is unreadable, and a mutable bean can be sent half-configured. Some rules span several fields: a `GET` must not carry a body, and a body requires a `Content-Type`.

## 2. Intent

Separate the step-by-step construction of a complex object from its representation, so the same process can produce validated, immutable results.

## 3. Structure

```mermaid
classDiagram
    class ApiRequest {
        -HttpMethod method
        -URI uri
        -Map headers
        -Map queryParams
        -String body
        -Duration timeout
        -ApiRequest(Builder)
        +builder(method, uri) Builder$
        +toBuilder() Builder
        +fullUrl() String
    }
    class Builder {
        <<ApiRequest.Builder>>
        +header(name, value) Builder
        +queryParam(name, value) Builder
        +body(body) Builder
        +timeout(Duration) Builder
        +build() ApiRequest
    }
    class ApiRequests {
        <<Director>>
        +getJson(uri) Builder$
        +postJson(uri, json, token) Builder$
    }
    class HttpMethod {
        <<enumeration>>
        GET DELETE POST PUT PATCH
        +bodyAllowed() boolean
    }
    class InvalidRequestException
    ApiRequest +-- Builder
    Builder ..> ApiRequest : creates
    Builder ..> InvalidRequestException : throws
    ApiRequests ..> Builder : drives
    ApiRequest --> HttpMethod
```

Roles: `ApiRequest` is the product, `ApiRequest.Builder` the builder, `ApiRequests` an optional director with canned recipes.

## 4. Implementation walkthrough

The product constructor is private and takes the builder, copying state into unmodifiable collections (headers are case-insensitive via `TreeMap(String.CASE_INSENSITIVE_ORDER)`):

```java
private ApiRequest(Builder b) {
    ...
    this.headers = Collections.unmodifiableMap(copy);
    this.queryParams = Collections.unmodifiableMap(new LinkedHashMap<>(b.queryParams));
}
```

Setters validate single values and return `this` for chaining. All cross-field invariants are enforced once in `build()`:

```java
if (body != null && !method.bodyAllowed()) {
    throw new InvalidRequestException(method + " requests must not have a body");
}
if (body != null && !headers.containsKey("Content-Type")) {
    throw new InvalidRequestException("A body requires a Content-Type header");
}
```

`build()` also checks the scheme is `http`/`https`, a host exists and the timeout is positive (default 30 seconds). `toBuilder()` returns a pre-filled builder so you can derive a modified copy without mutating the original. The director `ApiRequests.postJson` sets `Accept`, `Content-Type`, `Authorization: Bearer ...` and the body, and returns the builder so callers can still customise.

## 5. Usage example (`BuilderMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant B as ApiRequest.Builder
    participant R as ApiRequest
    C->>B: ApiRequest.builder(GET, uri)
    C->>B: queryParam("status","OPEN")
    C->>B: timeout(5s)
    C->>B: build()
    B->>B: validate invariants
    B->>R: new ApiRequest(this)
    R-->>C: immutable request
```

```java
ApiRequest search = ApiRequest.builder(HttpMethod.GET, "https://api.example.com/v1/orders")
        .queryParam("status", "OPEN").queryParam("limit", "50")
        .timeout(Duration.ofSeconds(5)).build();
// GET https://api.example.com/v1/orders?status=OPEN&limit=50

ApiRequest.builder(HttpMethod.GET, "https://api.example.com").body("oops").build();
// throws InvalidRequestException: GET requests must not have a body
```

## 6. Trade-offs, pitfalls, when NOT to use

- Invalid objects cannot exist: validation happens in one place and the product is immutable.
- Extra code and an intermediate mutable object. For objects with only a few fields, use a record or constructor.
- The builder is not thread-safe and is meant for single-threaded assembly; do not share one across threads. `build()` can be called repeatedly and each product copies the state (see the `builderReuse` test).
- Pitfall: validating only in setters misses cross-field rules; keep those in `build()`.
- A director is worth it only if a recipe is reused; inline it otherwise.

**Related patterns:** Abstract Factory and Prototype can also create complex objects (but in one call); Composite objects are often assembled with builders; `toBuilder()` echoes Prototype's copy-then-modify idea.

## 7. Source, tests, run

- [`ApiRequest`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/ApiRequest.java)
- [`ApiRequests`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/ApiRequests.java)
- [`HttpMethod`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/HttpMethod.java)
- [`BuilderMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/BuilderMain.java)
- [`ApiRequestBuilderTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/builder/ApiRequestBuilderTest.java)

```bash
./gradlew test --tests ApiRequestBuilderTest
```
