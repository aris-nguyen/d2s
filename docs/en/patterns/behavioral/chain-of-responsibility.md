# Chain of Responsibility

## 1. Real-world problem

Before an order is accepted, an e-commerce backend must authenticate the caller, check the role, apply a rate limit, make sure the cart is not empty and verify stock. Putting all of that in one `if`-ladder makes the checkout method long, hard to reorder and impossible to reuse (for example, a "reorder" flow that skips the rate limit).

## 2. Intent

Pass a request along a chain of handlers, where each handler decides either to reject it or to hand it to the next one, so the sender does not know which handler does the work.

## 3. Structure

```mermaid
classDiagram
    class OrderValidationHandler {
        <<interface>>
        +handle(OrderRequest, ValidationChain) ValidationResult
    }
    class ValidationChain {
        <<interface>>
        +proceed(OrderRequest) ValidationResult
    }
    class AuthenticationHandler
    class RoleAuthorizationHandler
    class RateLimitHandler
    class CartValidationHandler
    class InventoryCheckHandler
    class OrderValidationPipeline {
        +validate(OrderRequest) ValidationResult
        +validateOrThrow(OrderRequest)
    }
    class ValidationResult {
        <<sealed interface>>
    }
    OrderValidationHandler <|.. AuthenticationHandler
    OrderValidationHandler <|.. RoleAuthorizationHandler
    OrderValidationHandler <|.. RateLimitHandler
    OrderValidationHandler <|.. CartValidationHandler
    OrderValidationHandler <|.. InventoryCheckHandler
    OrderValidationPipeline o-- OrderValidationHandler
    OrderValidationHandler ..> ValidationChain : next
    OrderValidationHandler ..> ValidationResult
```

GoF role mapping:

| GoF role | Class |
|---|---|
| Handler | `OrderValidationHandler` (functional interface) |
| ConcreteHandler | `AuthenticationHandler`, `RoleAuthorizationHandler`, `RateLimitHandler`, `CartValidationHandler`, `InventoryCheckHandler` |
| Client / chain assembler | `OrderValidationPipeline` and its `Builder` |
| Request | `OrderRequest` (record) |

```mermaid
sequenceDiagram
    participant C as Client
    participant P as OrderValidationPipeline
    participant A as AuthenticationHandler
    participant R as RoleAuthorizationHandler
    C->>P: validate(request)
    P->>A: handle(request, next)
    alt token missing
        A-->>C: Rejected(AUTH_FAILED)
    else token ok
        A->>R: next.proceed(request)
        R-->>C: Passed or Rejected(FORBIDDEN)
    end
```

## 4. Implementation walkthrough

The handler does not hold a `next` field. Instead the "rest of the chain" is passed in as a `ValidationChain` argument, so handlers are stateless and shareable:

```java
@FunctionalInterface
public interface OrderValidationHandler {
    ValidationResult handle(OrderRequest request, ValidationChain next);
}
```

A concrete handler either short-circuits with a `Rejected` result or calls `next.proceed(request)`:

```java
if (request.lines().isEmpty()) {
    return ValidationResult.rejected(CODE, "Cart validation failed: Order cart cannot be empty");
}
return next.proceed(request);
```

`OrderValidationPipeline.link(index)` builds the chain lazily from an immutable list. The terminal link returns `ValidationResult.passed()`:

```java
private ValidationChain link(int index) {
    if (index == handlers.size()) {
        return request -> ValidationResult.passed();
    }
    OrderValidationHandler handler = handlers.get(index);
    return request -> handler.handle(request, link(index + 1));
}
```

The outcome is a `sealed interface ValidationResult` with `Passed` and `Rejected(code, message)`, so callers can pattern-match instead of catching exceptions. `validateOrThrow` converts a rejection into a `ValidationException` that carries the `code`.

## 5. Usage example

From `ChainOfResponsibilityMain`:

```java
OrderValidationPipeline pipeline = OrderValidationPipeline.builder()
        .add(new AuthenticationHandler())
        .add(new RoleAuthorizationHandler(Set.of(OrderRequest.Role.CUSTOMER)))
        .add(new RateLimitHandler(60))
        .add(new CartValidationHandler())
        .add(new InventoryCheckHandler(sku -> stock.getOrDefault(sku, 0)))
        .build();

pipeline.validate(new OrderRequest("ORD-1002", null, Role.CUSTOMER, 10, lines));
// Rejected[code=AUTH_FAILED, ...]
```

Order `ORD-1003` asks for 20 pens with only 5 in stock and is rejected by `InventoryCheckHandler` with `OUT_OF_STOCK`.

## 6. Trade-offs and pitfalls

- Order matters: put cheap checks (authentication, rate limit) before expensive ones (inventory lookup). The builder does not enforce this.
- A handler that returns a result without calling `next.proceed` silently skips every later check. That is the intended short-circuit for rejections, but a bug if it happens on the success path. The terminal link returns `passed()`, so reaching the end means all handlers approved.
- Debugging a deep chain is harder than reading one method; give every rejection a stable `code` (as `AUTH_FAILED`, `FORBIDDEN`, `RATE_LIMITED`, `EMPTY_CART`, `OUT_OF_STOCK` do).
- Do NOT use it when every step must always run and results are combined (use a plain list of validators that collects all errors), or when there are only two fixed steps.
- Related: Decorator (same wrapping shape, but all layers run), Command (a request can be a command), Strategy (picks one algorithm instead of passing along).

## 7. Source and tests

- Source: [`chain/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/)
- Demo: [`ChainOfResponsibilityMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/ChainOfResponsibilityMain.java)
- Test: [`ChainOfResponsibilityTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/ChainOfResponsibilityTest.java)

```bash
./gradlew test --tests ChainOfResponsibilityTest
```
