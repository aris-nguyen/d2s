# Behavioral patterns

Behavioral patterns describe how objects collaborate and distribute responsibility. Every page follows the same outline: real-world problem, intent, structure (Mermaid), implementation walkthrough, usage example, trade-offs, and links to source and tests. Vietnamese versions live in [`docs/vi/patterns/behavioral`](../../../vi/patterns/behavioral/README.md).

| Pattern | Intent | Real-world scenario | Page |
|---|---|---|---|
| Chain of Responsibility | Pass a request along handlers until one rejects or all accept | Order validation: auth, role, rate limit, cart, inventory | [chain-of-responsibility](./chain-of-responsibility.md) |
| Command | Encapsulate a request as an object for undo, redo and audit | Shopping cart add/cancel with undo stack and audit log | [command](./command.md) |
| Interpreter | Define a grammar and evaluate sentences of it | Promotion eligibility rules written as text | [interpreter](./interpreter.md) |
| Iterator | Traverse a collection without exposing its structure | Lazily walking a paginated order-history API | [iterator](./iterator.md) |
| Mediator | Centralise how a set of objects communicate | Chat room with broadcast, whisper and membership rules | [mediator](./mediator.md) |
| Memento | Capture and restore state without breaking encapsulation | Editor snapshots with bounded undo/redo history | [memento](./memento.md) |
| Observer | Notify dependents automatically when an event occurs | Order events to email and inventory services | [observer](./observer.md) |
| State | Change behaviour when internal state changes | Order lifecycle: created, paid, shipped, delivered, cancelled | [state](./state.md) |
| Strategy | Make a family of algorithms interchangeable | Payment methods and shipping fee policies at checkout | [strategy](./strategy.md) |
| Template Method | Fix an algorithm skeleton, let subclasses fill steps | Contact import from CSV and JSON with shared flow | [template-method](./template-method.md) |
| Visitor | Add operations to a class hierarchy without changing it | Tax, shipping and labels over cart items | [visitor](./visitor.md) |

Source: [`app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/). Run all of them with:

```bash
./gradlew test --tests 'io.github.arisnguyen.d2s.pattern.behavioral.*'
```
