# Queue

## 1. Real-world problem

A support desk receives tickets faster than agents can handle them. The customer who waited longest must be served first (fairness), agents need constant-time hand-off, memory should be bounded at the intake, yet no customer may be turned away during a spike.

## 2. Structure and why it fits

Two FIFO implementations with different trade-offs share `QueueADT<T>`:

- `LinkedListQueue` - unbounded, one node per element.
- `CircularArrayQueue` - bounded ring buffer, no allocation after construction.

```mermaid
classDiagram
    class QueueADT~T~ {
        <<interface>>
        enQueue(T)
        deQueue() T
        peek() T
        size() int
        isEmpty() boolean
        clear()
    }
    class LinkedListQueue~T~ {
        -DoublyLinkedList list
    }
    class CircularArrayQueue~T~ {
        -Object[] ring
        -int head
        -int size
        +offer(T) boolean
        +isFull() boolean
        +capacity() int
        +remainingCapacity() int
    }
    class TicketDispatcher {
        -CircularArrayQueue intakeRing
        -QueueADT overflow
        +submit(String, String) Ticket
        +dispatchNext(String) Optional~Assignment~
    }
    QueueADT <|.. LinkedListQueue
    QueueADT <|.. CircularArrayQueue
    TicketDispatcher o-- CircularArrayQueue
    TicketDispatcher o-- LinkedListQueue
```

## 3. How it works

**LinkedListQueue** delegates to a `DoublyLinkedList`: `enQueue` = `addLast`, `deQueue` = `removeFirst`, `peek` = `get(0)`. Both ends are O(1), and it never refuses an element (at the cost of unbounded memory).

**CircularArrayQueue** stores elements in a fixed `Object[] ring` with a `head` index and a `size`. The tail is never stored; it is derived:

```java
ring[(head + size) % ring.length] = element;   // offer: write at the logical tail
...
head = (head + 1) % ring.length;               // deQueue: advance head, null the old slot
```

- `offer(e)` returns `false` when full; `enQueue(e)` throws `IllegalStateException("Queue is full ...")`. This is the back-pressure hook.
- No element ever moves, so every operation is O(1) worst case (no amortization, no resizing).
- `deQueue` nulls the vacated slot so the object can be collected; `clear()` resets `head` to 0.
- Iteration walks `(head + visited) % length` from front to back and is fail-fast.

Both queues throw `NoSuchElementException("Queue is empty")` from `deQueue()`/`peek()` when empty and allow `null` elements.

## 4. Complexity

| Operation | LinkedListQueue | CircularArrayQueue |
|---|---|---|
| `enQueue` / `offer` | O(1) | O(1) worst case |
| `deQueue`, `peek` | O(1) | O(1) worst case |
| `size`, `isEmpty` (`isFull`) | O(1) | O(1) |
| `clear` | O(n) | O(n) |
| Memory | one node per element, unbounded | fixed array of `capacity` |

## 5. Use-case walkthrough: ticket dispatcher

[`TicketDispatcher.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/usecase/TicketDispatcher.java) combines both queues so global arrival order is preserved:

1. `submit(customer, subject)` creates a [`Ticket`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/usecase/Ticket.java) with an increasing id. It goes to the ring only if overflow is empty and `intakeRing.offer(ticket)` succeeds; otherwise it joins the `overflow` `LinkedListQueue`. Checking overflow first matters: a newer ticket must never jump ahead of one already waiting.
2. `dispatchNext(agent)` dequeues from the ring, returns an [`Assignment`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/usecase/Assignment.java), then `refillIntake()` moves tickets from overflow into freed ring slots. It returns `Optional.empty()` when no ticket is waiting.
3. `peekNext()`, `waitingCount()` and `overflowCount()` report state without changing it.

The constructor takes `intakeCapacity` (at least 1). Core source: [`CircularArrayQueue.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/CircularArrayQueue.java), [`LinkedListQueue.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/LinkedListQueue.java). `BinarySearchTree` also uses `LinkedListQueue` for level-order traversal and `height()`.

## 6. Pitfalls / when NOT to use

- `LinkedListQueue` has no memory ceiling; a runaway producer will exhaust the heap. Prefer `CircularArrayQueue` at system edges.
- `CircularArrayQueue` has a fixed capacity chosen up front; callers must handle `false` from `offer` (or the exception from `enQueue`).
- A queue is strictly FIFO: no priorities, no removal from the middle, no search. Use a tree or other structure if you need those.
- Not thread-safe; a real producer/consumer buffer needs external synchronisation.

## 7. Run it

```bash
./gradlew test --tests LinkedListQueueTest
./gradlew test --tests CircularArrayQueueTest
./gradlew test --tests TicketDispatcherTest

# demo
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.queue.usecase.TicketDispatcherMain
```
