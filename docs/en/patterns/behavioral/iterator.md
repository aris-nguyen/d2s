# Iterator

## 1. Real-world problem

A remote order-history API returns results in pages with a "next page" token. Callers just want to loop over all orders, without managing tokens, without loading every page up front, and without knowing how many remote calls are needed.

## 2. Intent

Provide a way to access the elements of an aggregate sequentially without exposing its underlying representation.

## 3. Structure

```mermaid
classDiagram
    class Iterable~T~ {
        <<interface>>
        +iterator() Iterator
    }
    class Iterator~T~ {
        <<interface>>
        +hasNext() boolean
        +next() T
    }
    class PagedIterable~T~ {
        +iterator() Iterator
        +stream() Stream
    }
    class PageCursor~T~ {
        -current Iterator
        -nextToken String
        +hasNext() boolean
        +next() T
    }
    class PageFetcher~T~ {
        <<functional interface>>
        +fetch(String) Page
    }
    class Page~T~ {
        <<record>>
        items, nextToken
    }
    class OrderHistoryApi {
        +fetchPage(String) Page
        +history() PagedIterable
    }
    Iterable <|.. PagedIterable
    Iterator <|.. PageCursor
    PagedIterable ..> PageCursor : creates
    PagedIterable o-- PageFetcher
    PageFetcher ..> Page
    OrderHistoryApi ..> PagedIterable
```

| GoF role | Class |
|---|---|
| Aggregate | `PagedIterable<T>` (implements `Iterable<T>`) |
| Iterator | `PageCursor<T>` (private nested, implements `Iterator<T>`) |
| Data source | `PageFetcher<T>`, concretely `OrderHistoryApi::fetchPage` |
| Element / page | `OrderSummary`, `Page<T>` |

## 4. Implementation walkthrough

`PagedIterable` is a thin factory. Every call to `iterator()` returns a fresh `PageCursor`, so the same iterable can be traversed several times (the tests do this twice):

```java
public Iterator<T> iterator() { return new PageCursor<>(fetcher); }
```

The cursor is lazy. Nothing is fetched until `hasNext()` runs, and it loops past empty pages:

```java
public boolean hasNext() {
    while (!current.hasNext() && !exhausted) {
        loadNextPage();
    }
    return current.hasNext();
}
```

`loadNextPage()` fetches with the saved token, swaps `current` to the new page's iterator, and marks `exhausted` when `nextToken` is `null`. It also guards against a misbehaving server: if the returned token equals the one just requested it throws `IllegalStateException("Pagination cursor did not advance")` instead of looping forever. `Page` copies its list defensively, and the iterator does not support `remove()`.

`OrderHistoryApi` simulates the remote service with `offset:N` tokens and counts `calls()`, which the tests use to prove laziness.

## 5. Usage example

From `IteratorMain` (7 orders, page size 3):

```java
OrderHistoryApi api = new OrderHistoryApi(orders, 3);
for (OrderSummary order : api.history()) {
    System.out.println(order.id() + " total=" + order.total()
            + " (remote calls so far: " + api.calls() + ")");
}
```

The counter goes 1, 1, 1, 2, 2, 2, 3: pages are fetched only when the previous one is consumed. `api.history().stream().findFirst()` makes just one remote call.

## 6. Trade-offs and pitfalls

- The cursor is stateful and not thread-safe; give each thread its own iterator.
- Pages are fetched on demand, so a network failure can surface in the middle of a `for` loop as an unchecked exception.
- Results reflect the data at fetch time; if the remote data changes between pages you may see duplicates or gaps (a limitation of offset tokens; keyset tokens are safer).
- Do NOT write a custom iterator when a `List`, `Stream.iterate` or `Stream.generate` already does the job; hand-rolled iterators are for cases like this where a lazy external source needs hiding.
- Related: Composite (iterate over trees), Factory Method (`iterator()` is one), Memento (a cursor can snapshot its position), Visitor.

## 7. Source and tests

- Source: [`iterator/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/)
- Demo: [`IteratorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/IteratorMain.java)
- Test: [`IteratorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/IteratorTest.java)

```bash
./gradlew test --tests IteratorTest
```
