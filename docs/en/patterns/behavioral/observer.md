# Observer

## 1. Real-world problem

When an order is paid or cancelled, several unrelated things must happen: email the customer, hold or release stock, maybe update analytics. If the order code calls each service directly, it depends on all of them, and adding or removing a reaction means editing order code. One failing service (for example analytics) must also not stop the others.

## 2. Intent

Define a one-to-many dependency so that when one object publishes an event, all its subscribers are notified automatically.

## 3. Structure

```mermaid
classDiagram
    class OrderEventBus {
        -observers CopyOnWriteArrayList
        +subscribe(OrderObserver) Subscription
        +unsubscribe(OrderObserver) boolean
        +publish(OrderEvent) int
    }
    class OrderObserver {
        <<functional interface>>
        +onOrderEvent(OrderEvent)
    }
    class EmailNotificationService
    class InventoryManagementService
    class OrderEvent {
        <<record>>
        orderId, status, customerEmail, totalAmount, occurredAt
    }
    class OrderStatus {
        <<enum>>
    }
    class Subscription {
        <<interface>>
        +close()
    }
    OrderObserver <|.. EmailNotificationService
    OrderObserver <|.. InventoryManagementService
    OrderEventBus o-- OrderObserver
    OrderEventBus ..> OrderEvent
    OrderEvent --> OrderStatus
    OrderEventBus ..> Subscription : returns
```

| GoF role | Class |
|---|---|
| Subject | `OrderEventBus` |
| Observer | `OrderObserver` |
| ConcreteObserver | `EmailNotificationService`, `InventoryManagementService`, lambdas |
| Event / state | `OrderEvent`, `OrderStatus` |

```mermaid
sequenceDiagram
    participant P as Publisher
    participant B as OrderEventBus
    participant E as EmailNotificationService
    participant I as InventoryManagementService
    P->>B: publish(event PAID)
    B->>E: onOrderEvent(event)
    B->>I: onOrderEvent(event)
    Note over B: a RuntimeException from one observer goes to failureHandler, the loop continues
```

## 4. Implementation walkthrough

The subject is a push-style event bus: observers receive the whole immutable `OrderEvent` record rather than querying the subject. Observers live in a `CopyOnWriteArrayList`, so iterating while another thread (or the observer itself) subscribes or unsubscribes is safe; the test `selfUnsubscribe` shows an observer removing itself during delivery.

`subscribe` returns a `Subscription` (an `AutoCloseable` lambda), so a caller can unsubscribe with try-with-resources and calling `close()` twice is harmless:

```java
public Subscription subscribe(OrderObserver observer) {
    observers.add(observer);
    return () -> observers.remove(observer);
}
```

`publish` isolates failures: each observer runs inside a `try`, a `RuntimeException` is passed to the injected `failureHandler`, and the loop continues. The method returns how many observers succeeded:

```java
try { observer.onOrderEvent(event); delivered++; }
catch (RuntimeException e) { failureHandler.accept(observer, e); }
```

Observers decide for themselves what matters. `InventoryManagementService` switches on `event.status()` and ignores everything except `PAID` and `CANCELLED`, while `EmailNotificationService` reacts to every status.

## 5. Usage example

From `ObserverMain`:

```java
OrderEventBus bus = new OrderEventBus(
        (observer, error) -> System.out.println("Observer failed: " + error.getMessage()));
bus.subscribe(email);
bus.subscribe(inventory);
bus.subscribe(event -> { throw new IllegalStateException("analytics down"); });

bus.publish(OrderEvent.now("ORD-2026-001", OrderStatus.PAID,
        "customer@example.com", new BigDecimal("299.99")));
```

Email and inventory still run although the third observer throws, and the failure is reported through the handler.

## 6. Trade-offs and pitfalls

- Delivery is synchronous on the publisher's thread, so a slow observer slows `publish`. Hand off to an executor if observers do I/O.
- Order of notification is subscription order but should not be relied upon.
- Only `RuntimeException` is isolated; an `Error` still propagates.
- Subscribers hold a strong reference from the bus, so forgetting to unsubscribe leaks them (the `Subscription` handle exists for this reason).
- Events are not persisted or retried; this is an in-process bus, not a message broker.
- Do NOT use it when exactly one collaborator needs the result (call it directly), or when delivery guarantees across processes are needed (use a message queue).
- Related: Mediator (centralised two-way routing rules), Command (events as commands), State (the status values here are what `state` models).

## 7. Source and tests

- Source: [`observer/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/)
- Demo: [`ObserverMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/ObserverMain.java)
- Test: [`ObserverTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/ObserverTest.java)

```bash
./gradlew test --tests ObserverTest
```
