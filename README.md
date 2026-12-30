# d2s - Data Structures and Design Patterns in Java

`d2s` is a clean, educational, and modular implementation of fundamental data structures and the Gang of Four design patterns in Java 21. The data structures store their elements in custom-built components instead of Java's collection classes, to show core memory layouts, abstract data type (ADT) design and algorithmic mechanics. The patterns are shown with everyday domain examples such as orders, payments and notifications.

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [Implemented Data Structures](#implemented-data-structures)
  - [1. Lists (`dsa.list`)](#1-lists-dsalist)
  - [2. Stacks (`dsa.stack`)](#2-stacks-dsastack)
  - [3. Queues (`dsa.queue`)](#3-queues-dsaqueue)
  - [4. Hash Tables (`dsa.hashtable`)](#4-hash-tables-dsahashtable)
  - [5. Trees (`dsa.tree`)](#5-trees-dsatree)
- [Design Patterns](#design-patterns)
- [Architecture & Design Principles](#architecture--design-principles)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Building and Running](#building-and-running)
  - [Running Unit Tests](#running-unit-tests)

---

## Overview

Modern software often abstracts away underlying memory layouts and algorithmic nuances behind standard libraries. `d2s` explores and explains these structures by implementing them natively:

- **Self-contained**: Data structures store elements in custom-built components rather than Java collections (the one exception: the open addressing hash table returns a `java.util.List` from `keys()` and `values()`) (e.g., `ArrayBasedStack` is backed by `ArrayList`, `LinkedListQueue` is backed by `DoublyLinkedList`, and `BinarySearchTree`'s level-order iterator uses `LinkedListQueue`).
- **ADT-Driven**: Each data structure defines an interface contract specifying behavior, supported operations, and constraints.
- **Fail-Fast & Safe**: Modifiable collections track state updates using modification counters (`modificationCount`) to detect concurrent modifications during iteration.

---

## Implemented Data Structures

### 1. Lists (`dsa.list`)

- **`ListADT<T>`**: Common interface for sequential collections extending `Iterable<T>`.
  - Core operations: `size()`, `isEmpty()`, `clear()`, `addFirst()`, `addLast()`, `add(index, data)`, `get(index)`, `set(index, data)`, `removeFirst()`, `removeLast()`, `removeAt(index)`, `remove(object)`, `indexOf(object)`, `contains(object)`.
- **`ArrayList<T>` (`dsa.list.arraylist`)**:
  - Dynamic array implementation with automatic geometric resizing (`grow()`).
  - Supports random access by index in $O(1)$ time.
  - Linear-time shifting for insertions and deletions at non-tail positions.
- **`SinglyLinkedList<T>` (`dsa.list.linkedlist.singly`)**:
  - Unidirectional linked list with node pointers (`head`, `tail`).
  - Constant-time $O(1)$ head insertion and deletion.
- **`DoublyLinkedList<T>` (`dsa.list.linkedlist.doubly`)**:
  - Bidirectional linked list with `prev` and `next` pointers.
  - Constant-time $O(1)$ insertions and removals at both ends (`head` and `tail`).

### 2. Stacks (`dsa.stack`)

- **`StackADT<T>`**: Standard LIFO (Last-In, First-Out) interface.
  - Methods: `push(element)`, `pop()`, `top()`, `size()`, `isEmpty()`.
- **`ArrayBasedStack<T>`**:
  - Stack implemented on top of the custom `ArrayList<T>`.
  - Amortized $O(1)$ push and pop operations with zero reliance on `java.util.Stack`.

### 3. Queues (`dsa.queue`)

- **`QueueADT<T>`**: Standard FIFO (First-In, First-Out) interface extending `Iterable<T>`.
  - Methods: `enQueue(element)`, `deQueue()`, `peek()`, `size()`, `isEmpty()`.
- **`LinkedListQueue<T>`**:
  - Queue implemented using the custom `DoublyLinkedList<T>`.
  - Guaranteed $O(1)$ enqueue and dequeue operations without memory waste from shifts.

### 4. Hash Tables (`dsa.hashtable`)

- **`HashTableADT<K, V>`**: Key-value associative mapping interface extending `Iterable<K>`.
  - Methods: `insert(key, value)`, `get(key)`, `remove(key)`, `has(key)`, `size()`, `isEmpty()`, `clear()`.
- **Separate Chaining (`dsa.hashtable.separatechaining`)**:
  - `SeparateChainingHashTable<K, V>` resolves collisions using buckets of `DoublyLinkedList<Node<K, V>>`.
  - Automatic table resizing and rehashing when load factor exceeds threshold.
- **Open Addressing (`dsa.hashtable.openaddressing`)**:
  - `OpenAddressingHashTable<K, V>` uses contiguous memory slots with tombstone markers for deleted elements.
  - Configurable collision resolution strategies:
    - **`LinearProbe`**: $h(k, i) = (h(k) + i) \pmod N$
    - **`QuadraticProbe`**: $h(k, i) = (h(k) + c_1 i + c_2 i^2) \pmod N$
    - **`DoubleHashingProbingStrategy`**: $h(k, i) = (h_1(k) + i \cdot h_2(k)) \pmod N$
  - Flexible capacity policies:
    - **`PrimeCapacityPolicy`**: Ensures bucket capacity is always prime.
    - **`PowerOfTwoCapacityPolicy`**: Keeps capacity as powers of 2 for bitwise masking.
    - **`LinearProbingCapacityPolicy`**: Dynamic growth tailored to linear probing constraints.
  - **`OpenAddressingHashTableFactory`**: Fluent helper for building preconfigured hash table variants.

### 5. Trees (`dsa.tree`)

- **`TreeADT<T extends Comparable<T>>`**: Binary Search Tree interface extending `Iterable<T>`.
  - Methods: `add(element)`, `remove(element)`, `contains(element)`, `height()`, `findMin()`, `findMax()`, `size()`, `isEmpty()`, `clear()`, `traverse(order)`.
- **`BinarySearchTree<T>`**:
  - Binary search tree ordering property: left subtree $\le$ node $<$ right subtree.
  - Node deletion handling all three cases: leaf node, single child, and two children (using in-order successor).
  - Four iterative traversal orders (non-recursive, maintaining traversal state on the heap):
    - **`PRE_ORDER`**: Node $\to$ Left $\to$ Right (using `ArrayBasedStack`).
    - **`IN_ORDER`**: Left $\to$ Node $\to$ Right (produces sorted order; default iterator).
    - **`POST_ORDER`**: Left $\to$ Right $\to$ Node (using two stacks).
    - **`LEVEL_ORDER`**: Breadth-First Search level by level (using `LinkedListQueue`).
  - Fail-fast traversal with `ConcurrentModificationException` on structural mutations during iteration.

---

## Design Patterns

### Creational (`pattern.creational`)

| Pattern | Example | Demo class |
|---|---|---|
| Singleton | A shared database connection | [`SingletonMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/SingletonMain.java) |
| Factory Method | Payment processors that create their payment method | [`FactoryMethodMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/FactoryMethodMain.java) |
| Abstract Factory | Light and dark UI themes | [`AbstractFactoryMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/AbstractFactoryMain.java) |
| Builder | Building a user object step by step | [`BuilderMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/BuilderMain.java) |
| Prototype | Cloning email templates from a registry | [`PrototypeMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/PrototypeMain.java) |

### Structural (`pattern.structural`)

| Pattern | Example | Demo class |
|---|---|---|
| Adapter | Wrapping a legacy XML payment service | [`AdapterMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/AdapterMain.java) |
| Bridge | Notification types combined with email, SMS or Slack senders | [`BridgeMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/BridgeMain.java) |
| Composite | A file system of files and directories | [`CompositeMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/CompositeMain.java) |
| Decorator | Adding compression and encryption to a data source | [`DecoratorMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/DecoratorMain.java) |
| Facade | Order fulfilment across inventory, payment and shipping | [`FacadeMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/FacadeMain.java) |
| Flyweight | Sharing text styles between characters | [`FlyweightMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/FlyweightMain.java) |
| Proxy | Caching videos from a remote service | [`ProxyMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/ProxyMain.java) |

### Behavioral (`pattern.behavioral`)

| Pattern | Example | Demo class |
|---|---|---|
| Chain of Responsibility | Order validation: authentication, rate limit, cart, inventory | [`ChainOfResponsibilityMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/ChainOfResponsibilityMain.java) |
| Command | Cart actions with undo | [`CommandMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/command/CommandMain.java) |
| Interpreter | Discount and eligibility rules | [`InterpreterMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/interpreter/InterpreterMain.java) |
| Iterator | Walking through a book shelf | [`IteratorMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/IteratorMain.java) |
| Mediator | A chat room | [`MediatorMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/MediatorMain.java) |
| Memento | Editor history and restore | [`MementoMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/MementoMain.java) |
| Observer | Order status events sent to email and inventory | [`ObserverMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/ObserverMain.java) |
| State | The life cycle of an order | [`StateMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/state/StateMain.java) |
| Strategy | Interchangeable payment methods in a shopping cart | [`StrategyMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/StrategyMain.java) |
| Template Method | Mining PDF and CSV files with the same steps | [`TemplateMethodMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/TemplateMethodMain.java) |
| Visitor | Tax and shipping calculation for cart items | [`VisitorMain`](app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/VisitorMain.java) |

---

## Architecture & Design Principles

1. **Layered Interfaces**: High-level abstract data types (`*ADT`) decouple consumers from underlying implementations.
2. **Reusability across Modules**: Higher-level data structures reuse lower-level primitives created in this repository:
   - `ArrayBasedStack` $\to$ `ArrayList`
   - `LinkedListQueue` $\to$ `DoublyLinkedList`
   - `SeparateChainingHashTable` $\to$ `DoublyLinkedList`
   - `BinarySearchTree.LevelOrderIterator` $\to$ `LinkedListQueue`
   - `BinarySearchTree.PreOrderIterator` $\to$ `ArrayBasedStack`
3. **Unit Testing**: Data structures and patterns have JUnit 5 tests. The data structure tests cover edge cases (empty states, null inputs, capacity expansion, duplicate handling, and concurrent modification checks).

---

## Project Structure

```text
d2s/
├── app/
│   ├── src/
│   │   ├── main/java/io/github/arisnguyen/d2s/
│   │   │   ├── App.java
│   │   │   ├── pattern/
│   │   │   │   ├── behavioral/
│   │   │   │   ├── creational/
│   │   │   │   └── structural/
│   │   │   └── dsa/
│   │   │       ├── hashtable/
│   │   │       │   ├── HashTableADT.java
│   │   │       │   ├── Node.java
│   │   │       │   ├── openaddressing/
│   │   │       │   │   ├── capacity/
│   │   │       │   │   ├── probing/
│   │   │       │   │   ├── OpenAddressingHashTable.java
│   │   │       │   │   └── OpenAddressingHashTableFactory.java
│   │   │       │   └── separatechaining/
│   │   │       │       └── SeparateChainingHashTable.java
│   │   │       ├── list/
│   │   │       │   ├── ListADT.java
│   │   │       │   ├── arraylist/
│   │   │       │   │   ├── ArrayList.java
│   │   │       │   │   └── ArrayListADT.java
│   │   │       │   └── linkedlist/
│   │   │       │       ├── LinkedListADT.java
│   │   │       │       ├── Node.java
│   │   │       │       ├── doubly/
│   │   │       │       └── singly/
│   │   │       ├── queue/
│   │   │       │   ├── LinkedListQueue.java
│   │   │       │   └── QueueADT.java
│   │   │       ├── stack/
│   │   │       │   ├── ArrayBasedStack.java
│   │   │       │   └── StackADT.java
│   │   │       └── tree/
│   │   │           ├── BinarySearchTree.java
│   │   │           ├── Node.java
│   │   │           ├── TreeADT.java
│   │   │           └── TreeTraversalOrder.java
│   │   └── test/java/io/github/arisnguyen/d2s/
│   │       ├── AppTest.java
│   │       └── dsa/
│   │           ├── hashtable/
│   │           ├── list/
│   │           ├── queue/
│   │           ├── stack/
│   │           └── tree/
│   └── build.gradle
├── gradle/
├── gradlew
├── gradlew.bat
├── settings.gradle
└── README.md
```

---

## Getting Started

### Prerequisites

- **Java**: JDK 21 or higher
- **Gradle**: Gradle 9.x (or use the included `./gradlew` wrapper)

### Building and Running

Compile the project:

```bash
./gradlew build
```

Run a demo. Every data structure and pattern has its own `*Main` class:

```bash
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.pattern.behavioral.state.StateMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.tree.BinarySearchTreeMain
```

### Running Unit Tests

Execute the comprehensive test suite:

```bash
./gradlew test
```

To force rerun all unit tests and view the output report:

```bash
./gradlew test --rerun
```

Test reports are generated in HTML format at `app/build/reports/tests/test/index.html`.
