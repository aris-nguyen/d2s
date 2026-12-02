# d2s: Data Structures & Design Patterns, Built from Scratch in Java

`d2s` is a teaching-quality reference of **7 data-structure families** and **22 GoF design patterns**, each solved through a realistic use case (shopping carts, order pipelines, browser history, payment gateways, ...) instead of toy examples. It targets Java 21 and is fully covered by JUnit 5 tests.

- **From scratch**: the data structures never use `java.util` collections internally. Higher-level structures reuse the lower-level ones in this repo (e.g. the stack sits on `ArrayList`, the queue on `DoublyLinkedList`).
- **Use-case driven**: every topic ships a demo and tests built around a concrete business scenario.
- **Production habits**: immutability (`record`, `final`), sealed hierarchies, constructor injection, fail-fast iterators, explicit complexity in Javadoc.
- **Documented**: a guide per topic in [English](docs/en) and [Vietnamese](docs/vi).

## Table of Contents

- [Data structures](#data-structures)
- [Design patterns](#design-patterns)
- [Documentation](#documentation)
- [Getting started](#getting-started)
- [Project structure](#project-structure)
- [Conventions](#conventions)
- [Contributing workflow](#contributing-workflow)

## Data structures

Package: `io.github.arisnguyen.d2s.dsa`. Guides: [`docs/en/dsa`](docs/en/dsa/README.md).

| Structure | Implementations | Real-world use cases |
|---|---|---|
| List | `ArrayList`, `SinglyLinkedList`, `DoublyLinkedList` (with cursor) | Shopping cart and paginated catalog; music playlist; browser back/forward history |
| Stack | `ArrayBasedStack` | Editor undo/redo; bracket and expression validation |
| Queue | `LinkedListQueue`, `CircularArrayQueue` (bounded ring buffer) | Support-ticket dispatcher with overflow handling |
| Hash table | Separate chaining; open addressing with linear, quadratic and double-hashing probes and prime / power-of-two capacity policies | Session store; word-frequency counter; SKU inventory index |
| Binary search tree | `BinarySearchTree` (iterative, fail-fast; floor, ceiling, range, top-N; pre/in/post/level/reverse order) | Product price-range search; game leaderboard |

## Design patterns

Package: `io.github.arisnguyen.d2s.pattern`. Guides: [`docs/en/patterns`](docs/en/patterns).

**Creational**: [guides](docs/en/patterns/creational/README.md)

| Pattern | Scenario |
|---|---|
| Singleton | Application configuration registry (holder idiom, enum and double-checked variants) |
| Builder | Validated, immutable HTTP request |
| Factory Method | Notification sender per channel (email, SMS, push) |
| Abstract Factory | Cloud provider kit (AWS / GCP storage + queue) |
| Prototype | Document template registry with deep copy |

**Structural**: [guides](docs/en/patterns/structural/README.md)

| Pattern | Scenario |
|---|---|
| Adapter | Legacy XML payment service behind a modern gateway API |
| Bridge | Notification type × delivery channel |
| Composite | Product bundles with nested discounts |
| Decorator | HTTP client middleware: auth, retry, logging |
| Facade | Checkout across inventory, payment and shipping with rollback |
| Flyweight | 10,000 map markers sharing a handful of styles |
| Proxy | Lazy, caching and access-controlled video service |

**Behavioral**: [guides](docs/en/patterns/behavioral/README.md)

| Pattern | Scenario |
|---|---|
| Chain of Responsibility | Order validation pipeline |
| Command | Cart actions with undo, redo and audit log |
| Interpreter | Text-based discount and eligibility rule engine |
| Iterator | Lazy cursor over a paginated order-history API |
| Mediator | Chat room |
| Memento | Document editor with bounded version history |
| Observer | Order event bus (email, inventory) |
| State | Order lifecycle |
| Strategy | Payment and shipping-fee strategies |
| Template Method | CSV / JSON contact import pipeline |
| Visitor | Tax and shipping calculation over cart items |

## Documentation

| Language | Index |
|---|---|
| English | [`docs/en`](docs/en/README.md) |
| Tiếng Việt | [`docs/vi`](docs/vi/README.md) |

Each guide covers the real-world problem, structure (Mermaid diagrams), an implementation walkthrough, complexity or trade-offs, pitfalls, and links to source and tests.

## Getting started

**Prerequisites**: JDK 21 and the bundled Gradle wrapper (`./gradlew`).

```bash
./gradlew build        # compile and run all tests
./gradlew test         # tests only
./gradlew test --tests 'io.github.arisnguyen.d2s.pattern.behavioral.*'   # one group
./gradlew test --tests CommandTest                                       # one class
```

Run any demo (`*Main` class) with the `demo` task:

```bash
./gradlew :app:demo -Pdemo=io.github.arisnguyen.d2s.pattern.behavioral.command.CommandMain
./gradlew :app:demo -Pdemo=io.github.arisnguyen.d2s.dsa.tree.usecase.TreeScenarioMain
```

The HTML test report is written to `app/build/reports/tests/test/index.html`.

## Project structure

```text
d2s/
├── app/src/
│   ├── main/java/io/github/arisnguyen/d2s/
│   │   ├── dsa/                 # list, stack, queue, hashtable, tree (+ usecase/ per structure)
│   │   └── pattern/
│   │       ├── creational/      # singleton, builder, factorymethod, abstractfactory, prototype
│   │       ├── structural/      # adapter, bridge, composite, decorator, facade, flyweight, proxy
│   │       └── behavioral/      # chain, command, interpreter, iterator, mediator, memento,
│   │                            # observer, state, strategy, templatemethod, visitor
│   └── test/java/...            # mirrors main, JUnit 5 with @Nested / @DisplayName
├── docs/
│   ├── en/                      # English guides (dsa/, patterns/)
│   └── vi/                      # Vietnamese guides
└── README.md
```

## Conventions

- Java 21: records for values and events, sealed interfaces for closed hierarchies, enums for fixed sets.
- Guard clauses with clear exception messages; defensive copies and unmodifiable returns.
- No `System.out` outside the `*Main` demos; side effects (clock, logging, sinks) are injected.
- Every public type documents the problem it solves; data structures state the complexity of each operation.
- Tests use JUnit 5 with `@Nested` groups and `@DisplayName`, covering edge cases (empty, null, capacity, concurrent modification).

## Contributing workflow

Work happens on topic branches (`feat/...`, `refactor/...`, `docs/...`) merged into `develop` through pull requests, using [Conventional Commits](https://www.conventionalcommits.org/) (`feat(pattern): ...`, `refactor(dsa): ...`, `docs: ...`). `main` tracks releases.
