# Command

## 1. Real-world problem

A shopping cart needs undo and redo, plus an audit trail of what the user did. If the UI calls `cart.addItem(...)` directly, there is no object representing "the thing the user just did", so nothing to undo, replay or log.

## 2. Intent

Encapsulate a request as an object so it can be executed, undone, redone, queued and logged independently of who triggers it.

## 3. Structure

```mermaid
classDiagram
    class OrderCommand {
        <<interface>>
        +execute()
        +undo()
        +description() String
    }
    class AddItemCommand
    class CancelItemCommand
    class CartService {
        +addItem(Sku, int)
        +removeItem(Sku, int)
    }
    class Inventory {
        reserve(Sku, int)
        release(Sku, int)
    }
    class OrderCommandInvoker {
        -undoStack Deque
        -redoStack Deque
        +execute(OrderCommand)
        +undo() boolean
        +redo() boolean
        +auditLog() List~AuditEntry~
    }
    class AuditEntry {
        <<record>>
    }
    OrderCommand <|.. AddItemCommand
    OrderCommand <|.. CancelItemCommand
    AddItemCommand --> CartService
    CancelItemCommand --> CartService
    CartService --> Inventory
    OrderCommandInvoker o-- OrderCommand
    OrderCommandInvoker ..> AuditEntry
```

| GoF role | Class |
|---|---|
| Command | `OrderCommand` |
| ConcreteCommand | `AddItemCommand`, `CancelItemCommand` |
| Receiver | `CartService` (backed by `Inventory`) |
| Invoker | `OrderCommandInvoker` |
| Client | `CommandMain` |

```mermaid
sequenceDiagram
    participant U as Client
    participant I as OrderCommandInvoker
    participant K as AddItemCommand
    participant S as CartService
    U->>I: execute(command)
    I->>K: execute()
    K->>S: addItem(sku, qty)
    I->>I: undoStack.push, redoStack.clear
    U->>I: undo()
    I->>K: undo()
    K->>S: removeItem(sku, qty)
```

## 4. Implementation walkthrough

Each command stores its receiver and arguments, and implements the exact inverse in `undo()`:

```java
public void execute() { cart.addItem(sku, quantity); }
public void undo()    { cart.removeItem(sku, quantity); }
```

`CancelItemCommand` is the mirror image (execute removes, undo adds back). Both validate `quantity` at construction through `Inventory.requirePositive`, so an invalid command can never reach the stacks.

The invoker owns two `Deque`s. A command is pushed on the undo stack only after it succeeded, and a fresh `execute` clears the redo stack:

```java
public void execute(OrderCommand command) {
    run(command, Action.EXECUTED);
    undoStack.push(command);
    redoStack.clear();
}
```

Failures are audited and rethrown: if `command.execute()` throws, an `AuditEntry` with `Action.FAILED` is recorded and the command is not pushed. `undo()` peeks first and pops only after `command.undo()` succeeds, so a failing undo leaves the stacks consistent. Time comes from an injected `Clock`, which makes audit timestamps testable.

## 5. Usage example

From `CommandMain`:

```java
CartService cart = new CartService(new Inventory(Map.of(laptop, 10, phone, 20)));
OrderCommandInvoker invoker = new OrderCommandInvoker();

invoker.execute(new AddItemCommand(cart, laptop, 2));
invoker.execute(new AddItemCommand(cart, phone, 3));
invoker.undo();   // removes the 3 phones, stock goes back to 20
invoker.redo();   // adds them again
invoker.auditLog().forEach(System.out::println);
```

The audit log prints `EXECUTED`, `EXECUTED`, `UNDONE`, `REDONE` lines with each command's `description()`.

## 6. Trade-offs and pitfalls

- One class per operation adds boilerplate; for trivial actions a lambda-based command may be enough, but then you lose `description()` and a meaningful `undo()`.
- Undo only works if the inverse is exact. Here `Inventory.reserve/release` keep stock symmetrical; commands with external side effects (emails, payments) need compensating actions instead.
- Commands hold references to the receiver, so a long-lived undo stack retains objects. The stacks here are unbounded; cap them in production.
- The invoker is not thread-safe.
- Do NOT use it when you never need undo, queuing, logging or remote dispatch; a direct method call is simpler.
- Related: Memento (restores state instead of reversing operations), Chain of Responsibility, Strategy, Composite (macro commands).

## 7. Source and tests

- Source: [`command/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/command/)
- Demo: [`CommandMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/command/CommandMain.java)
- Test: [`CommandTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/command/CommandTest.java)

```bash
./gradlew test --tests CommandTest
```
