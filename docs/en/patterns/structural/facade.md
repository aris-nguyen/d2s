# Facade

## 1. Real-world problem

Placing an order touches three subsystems: inventory (reserve stock), payment (charge the customer) and shipping (schedule delivery). Each step can fail, and when a later step fails the earlier ones must be undone (refund the payment, release the stock). If every controller or job re-implements this sequence, the compensation logic gets copied, forgotten or reordered.

## 2. Intent

Provide a unified, simpler interface to a set of interfaces in a subsystem so the subsystem is easier to use.

## 3. Structure

```mermaid
classDiagram
    class CheckoutFacade {
        <<Facade>>
        +checkout(OrderRequest) CheckoutResult
        -rollback(List~Compensation~) List~String~
    }
    class InventoryService {
        <<interface>>
        +reserve(sku, qty)
        +release(sku, qty)
    }
    class PaymentService {
        <<interface>>
        +charge(customerId, amount) String
        +refund(paymentId)
    }
    class ShippingService {
        <<interface>>
        +schedule(orderId, address) String
        +cancel(trackingId)
    }
    class CheckoutResult {
        <<sealed interface>>
    }
    class Confirmed {
        <<record>>
        orderId, paymentId, trackingId
    }
    class Failed {
        <<record>>
        orderId, failedStep, reason, compensationErrors
    }
    class OrderRequest {
        <<record>>
    }
    CheckoutFacade --> InventoryService
    CheckoutFacade --> PaymentService
    CheckoutFacade --> ShippingService
    CheckoutFacade ..> OrderRequest
    CheckoutFacade ..> CheckoutResult
    CheckoutResult <|.. Confirmed
    CheckoutResult <|.. Failed
```

## 4. Implementation walkthrough

The facade exposes one method, `checkout`, and hides sequencing, error translation and compensation. It records an undo action after every successful step:

```java
for (OrderRequest.Line line : order.lines()) {
    inventory.reserve(line.sku(), line.quantity());
    undo.add(new Compensation("release " + line.sku(), () -> inventory.release(line.sku(), line.quantity())));
}
step = CheckoutResult.Step.PAYMENT;
String paymentId = payment.charge(order.customerId(), order.total());
undo.add(new Compensation("refund " + paymentId, () -> payment.refund(paymentId)));
step = CheckoutResult.Step.SHIPPING;
String trackingId = shipping.schedule(order.orderId(), order.address());
return new CheckoutResult.Confirmed(order.orderId(), paymentId, trackingId);
```

A `SubsystemException` anywhere becomes `Failed(orderId, step, reason, rollback(undo))`. `rollback` runs compensations in reverse order and collects (rather than throws) errors from compensations that themselves fail, so one failed refund does not stop the stock release. Results are a sealed interface, so callers handle `Confirmed` and `Failed` exhaustively instead of catching exceptions. `OrderRequest` validates its input and copies lines with `List.copyOf`.

The subsystems remain accessible directly; the facade is a convenience, not a wall.

## 5. Usage example (`FacadeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant F as CheckoutFacade
    participant I as InventoryService
    participant P as PaymentService
    participant S as ShippingService
    C->>F: checkout(O-2, address "Moon base")
    F->>I: reserve(BOOK, 2)
    F->>P: charge(bob, 40)
    P-->>F: PAY-bob
    F->>S: schedule(O-2, "Moon base")
    S-->>F: SubsystemException
    F->>P: refund(PAY-bob)
    F->>I: release(BOOK, 2)
    F-->>C: Failed(step=SHIPPING, ...)
```

In the demo, order `O-1` returns `Confirmed`; order `O-2` fails at `SHIPPING`, is rolled back, and the final stock is back to 3.

## 6. Trade-offs, pitfalls, when NOT to use

- Callers depend on one method and one result type; subsystem changes stay local.
- Risk of a god class: keep the facade thin and orchestration-only, not full of business rules.
- This is a saga-style best-effort rollback, not a transaction: if compensation fails, state can be inconsistent, which is why errors are reported in `compensationErrors` rather than swallowed.
- It is not distributed-safe as written (no idempotency keys or persistence of the undo log).
- Do not use a facade when the subsystem is already one simple call, or when clients genuinely need fine-grained control.

**Related patterns:** Adapter (converts one interface rather than simplifying many); Mediator (coordinates peers who know each other); Singleton (facades are often singletons); Abstract Factory (can hide how subsystems are created).

## 7. Source, tests, run

- [`CheckoutFacade`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/CheckoutFacade.java)
- [`CheckoutResult`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/CheckoutResult.java), [`OrderRequest`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/OrderRequest.java)
- [`InventoryService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/InventoryService.java), [`PaymentService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/PaymentService.java), [`ShippingService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/ShippingService.java)
- [`FacadeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/FacadeMain.java)
- [`CheckoutFacadeTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/facade/CheckoutFacadeTest.java)

```bash
./gradlew test --tests CheckoutFacadeTest
```
