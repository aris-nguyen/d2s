# State

## 1. Real-world problem

An order moves through `CREATED`, `PAID`, `SHIPPED`, `DELIVERED` or `CANCELLED`. What you may do depends on where it is: you cannot ship an unpaid order or cancel a shipped one. Encoding that with `if (status == ...)` checks in every method scatters the rules and makes illegal transitions easy to miss.

## 2. Intent

Let an object change its behaviour when its internal state changes, by delegating state-specific behaviour to state objects.

## 3. Structure

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PAID : pay
    CREATED --> CANCELLED : cancel
    PAID --> SHIPPED : ship
    PAID --> CANCELLED : cancel
    SHIPPED --> DELIVERED : deliver
    DELIVERED --> [*]
    CANCELLED --> [*]
```

```mermaid
classDiagram
    class Order {
        -state OrderState
        -history List~Transition~
        +pay()
        +ship()
        +deliver()
        +cancel()
        +state() OrderState
    }
    class OrderState {
        <<enum>>
        CREATED
        PAID
        SHIPPED
        DELIVERED
        CANCELLED
        ~pay() OrderState
        ~ship() OrderState
        ~deliver() OrderState
        ~cancel() OrderState
        +apply(Action) OrderState
        +isTerminal() boolean
    }
    class Action {
        <<enum>>
        PAY SHIP DELIVER CANCEL
    }
    class Transition {
        <<record>>
        from, to, action
    }
    class IllegalOrderTransitionException
    Order --> OrderState : state
    Order +-- Transition
    OrderState +-- Action
    OrderState ..> IllegalOrderTransitionException : throws
```

| GoF role | Class |
|---|---|
| Context | `Order` |
| State | `OrderState` (the enum type) |
| ConcreteState | the enum constants with bodies: `CREATED`, `PAID`, `SHIPPED` (`DELIVERED` and `CANCELLED` have none) |

## 4. Implementation walkthrough

`OrderState` is an enum whose constants override only the transitions they allow. The base methods reject everything by default:

```java
OrderState pay()     { throw reject(Action.PAY); }
OrderState ship()    { throw reject(Action.SHIP); }
// deliver(), cancel() likewise

CREATED { OrderState pay() { return PAID; }  OrderState cancel() { return CANCELLED; } },
PAID    { OrderState ship() { return SHIPPED; } OrderState cancel() { return CANCELLED; } },
SHIPPED { OrderState deliver() { return DELIVERED; } },
DELIVERED, CANCELLED;   // terminal: inherit only rejections
```

This "deny by default" shape means a new state is safe until you explicitly allow something. Each state method returns the next state rather than mutating the context, so states stay stateless singletons. `apply(Action)` dispatches with an exhaustive `switch` expression, so adding an `Action` without handling it is a compile error.

`Order` is thin. Each public method calls `apply`, which computes the next state first and only then records a `Transition` and swaps `state`:

```java
private void apply(OrderState.Action action) {
    OrderState next = state.apply(action);   // throws before any mutation
    history.add(new Transition(state, next, action));
    state = next;
}
```

If the transition is illegal, `IllegalOrderTransitionException` (carrying `from()` and `action()`) is thrown and neither state nor history changes. `history()` returns an immutable copy.

## 5. Usage example

From `StateMain`:

```java
Order order = new Order("ORD-2026-X");
order.pay();      // PAID
order.ship();     // SHIPPED
order.deliver();  // DELIVERED
try {
    order.cancel();
} catch (IllegalOrderTransitionException ex) {
    System.out.println("Blocked illegal transition: " + ex.getMessage());
}
// message: "Cannot cancel an order that is DELIVERED"
```

## 6. Trade-offs and pitfalls

- Enum-based states are compact when states carry no data of their own. If states need per-instance fields or heavy behaviour, use separate classes (or sealed records) instead.
- All transitions are in one file, which is easy to review but grows with the number of states and actions (the matrix is states x actions).
- The `Order` is mutable and not thread-safe; guard it externally if shared.
- Do NOT use it for two or three states with trivial rules; a boolean or a simple check is clearer.
- Related: Strategy (same delegation shape, but the client picks the strategy while states transition themselves), Observer (publish an event on each `Transition`), Memento (the history list is a lightweight audit log, not restorable snapshots).

## 7. Source and tests

- Source: [`state/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/state/)
- Demo: [`StateMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/state/StateMain.java)
- Test: [`StateTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/state/StateTest.java)

```bash
./gradlew test --tests StateTest
```
