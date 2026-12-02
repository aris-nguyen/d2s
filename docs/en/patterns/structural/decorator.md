# Decorator

## 1. Real-world problem

Every call to a partner API needs an `Authorization` header, a retry with exponential backoff for flaky 5xx responses, and a log line. Putting all that into one `HttpClient` subclass makes it a god class; subclassing for each combination (`RetryingLoggingClient`, `AuthLoggingClient`, ...) explodes. Different services want different subsets, in different orders.

## 2. Intent

Attach additional responsibilities to an object dynamically, offering a flexible alternative to subclassing.

## 3. Structure

```mermaid
classDiagram
    class ApiClient {
        <<functional interface, Component>>
        +send(ApiRequest) ApiResponse
    }
    class ApiClientDecorator {
        <<abstract, Decorator>>
        -ApiClient delegate
        #delegate() ApiClient
    }
    class AuthHeaderClient {
        -Supplier~String~ tokenSupplier
    }
    class RetryingClient {
        -int maxAttempts
        -Duration initialBackoff
        -Consumer~Duration~ sleeper
    }
    class LoggingClient {
        -Consumer~String~ log
    }
    ApiClient <|.. ApiClientDecorator
    ApiClientDecorator <|-- AuthHeaderClient
    ApiClientDecorator <|-- RetryingClient
    ApiClientDecorator <|-- LoggingClient
    ApiClientDecorator o--> ApiClient : wraps
```

The ConcreteComponent in the demo is a lambda (`flakyTransport`); `ApiClient` is a `@FunctionalInterface`, so any lambda is a valid base.

## 4. Implementation walkthrough

`ApiClientDecorator` stores the wrapped client and exposes it via `delegate()`. Each concrete decorator changes behaviour around that call.

`AuthHeaderClient` fetches the token at call time (so rotation works), fails fast if absent, and passes on an enriched copy of the immutable request:

```java
String token = tokenSupplier.get();
if (token == null || token.isBlank()) throw new IllegalStateException("No auth token available");
return delegate().send(request.withHeader("Authorization", "Bearer " + token));
```

`RetryingClient` retries on 5xx responses and `TransportException`, doubling the backoff each time. The sleeper is injected so tests (and the demo) do not really sleep:

```java
if (!response.isServerError() || attempt == maxAttempts) return response;
...
sleeper.accept(backoff);
backoff = backoff.multipliedBy(2);
```

Client errors (4xx) are returned immediately, never retried. After the last attempt the final 5xx response is returned, or the `TransportException` is rethrown. `LoggingClient` logs `METHOD url -> status` or `failed: message` and rethrows.

## 5. Usage example (`DecoratorMain`)

```java
ApiClient client = new RetryingClient(
        new LoggingClient(new AuthHeaderClient(flakyTransport, () -> "secret-token"), System.out::println),
        5, Duration.ofMillis(100), d -> { });
client.send(ApiRequest.get("https://api.example.com/orders"));
```

```mermaid
sequenceDiagram
    participant C as Caller
    participant R as RetryingClient
    participant L as LoggingClient
    participant A as AuthHeaderClient
    participant T as transport (lambda)
    C->>R: send(request)
    R->>L: send(request)
    L->>A: send(request)
    A->>T: send(request + Authorization)
    T-->>A: 503
    A-->>L: 503
    L-->>R: logs "GET ... -> 503"
    R->>R: sleep(100ms), retry
    Note over R,T: third attempt returns 200
    R-->>C: ApiResponse(200)
```

Because logging sits inside retry, every attempt is logged. Reversing the order would log only the final result: order is part of the design (`Composition.order` test).

## 6. Trade-offs, pitfalls, when NOT to use

- Behaviours are composable and testable in isolation; new ones need no change to existing classes.
- Many small wrapper objects, and stack traces get deeper.
- Order matters (retry outside auth re-fetches the token each attempt, which is usually desirable; the opposite may not be).
- Retrying non-idempotent requests is dangerous; this demo only models retries on server errors and transport failures, so apply it deliberately to idempotent calls.
- Decorators must not depend on a concrete wrapped type. Avoid for a single fixed behaviour: just put it in the class.

**Related patterns:** Proxy (same shape, but controls access rather than adding features; see the video service chain), Composite (recursive, many children), Adapter (changes interface), Chain of Responsibility.

## 7. Source, tests, run

- [`ApiClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/ApiClient.java), [`ApiClientDecorator`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/ApiClientDecorator.java)
- [`AuthHeaderClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/AuthHeaderClient.java), [`RetryingClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/RetryingClient.java), [`LoggingClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/LoggingClient.java)
- [`DecoratorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/DecoratorMain.java)
- [`ApiClientDecoratorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/decorator/ApiClientDecoratorTest.java)

```bash
./gradlew test --tests ApiClientDecoratorTest
```
