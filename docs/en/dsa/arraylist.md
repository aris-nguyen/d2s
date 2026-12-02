# ArrayList

## 1. Real-world problem

A shopping cart is rendered in insertion order, read by position on every page view ("line 3", "page 2 of 5"), and edited rarely and one line at a time. You need cheap positional reads and cheap iteration; the occasional O(n) shift on a short list does not matter.

## 2. Structure and why it fits

`ArrayList<T>` keeps elements in one contiguous `Object[]` plus a `size` counter. Contiguous storage gives O(1) indexed access and good cache locality. Growth is hidden behind `add`.

```mermaid
classDiagram
    class ListADT~T~ {
        <<interface>>
        size() int
        get(int) T
        add(int, T)
        removeAt(int) T
        indexOf(Object) int
    }
    class ArrayListADT~T~ {
        <<interface>>
    }
    class ArrayList~T~ {
        -Object[] elements
        -int size
        -int modCount
        +ensureCapacity(int)
        +trimToSize()
        +capacity() int
    }
    class ShoppingCart {
        -ArrayList~CartItem~ lines
        +addItem(CartItem)
        +page(int, int) Page
    }
    ListADT <|-- ArrayListADT
    ArrayListADT <|.. ArrayList
    ShoppingCart o-- ArrayList
```

## 3. How it works

- **Invariant:** elements live in `elements[0..size-1]`; slots from `size` upward are `null` so removed objects can be garbage collected.
- **Default capacity** is 10 (`new ArrayList<>()`), or pass your own with `new ArrayList<>(capacity)`; a negative capacity throws `IllegalArgumentException`.
- **Growth:** when `size == elements.length`, `growTo` allocates a new array of `max(1.5 x current, minCapacity)` (capped at `Integer.MAX_VALUE - 8`) and copies. That makes `addLast` amortized O(1).
- **Insert/remove in the middle** use `System.arraycopy` to shift the tail by one slot, so they are O(n).
- **Fail-fast iterators:** every structural change bumps `modCount`; the iterator remembers the value it started with and throws `ConcurrentModificationException` from `next()` if it differs. `set` is not structural.

```java
ArrayList<String> list = new ArrayList<>();
list.add("a");               // same as addLast
list.add(0, "z");            // shifts "a" right: O(n)
list.ensureCapacity(1_000);  // one reallocation for a bulk load
list.trimToSize();           // drop unused capacity
```

Errors follow the shared `ListADT` contract: bad indices raise `IndexOutOfBoundsException`, `removeFirst()`/`removeLast()` on an empty list raise `NoSuchElementException`, `null` elements are allowed.

## 4. Complexity

| Operation | Cost |
|---|---|
| `get`, `set`, `size`, `isEmpty`, `capacity` | O(1) |
| `add` / `addLast`, `removeLast` | amortized O(1) / O(1) |
| `addFirst`, `add(index, e)`, `removeFirst`, `removeAt` | O(n) shift |
| `indexOf`, `contains`, `remove(Object)` | O(n) |
| `clear`, `ensureCapacity`, `trimToSize` | O(n) |

## 5. Use-case walkthrough: shopping cart

[`ShoppingCart`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/usecase/ShoppingCart.java) stores `CartItem` lines in an `ArrayList`.

- `addItem` finds the SKU with a linear scan. A new SKU is appended with `addLast`; an existing SKU keeps its position and its quantity is merged via `lines.set(index, existing.withQuantity(...))`. A different price for the same SKU throws `IllegalArgumentException`.
- `updateQuantity(sku, 0)` removes the line with `removeAt`.
- `lineAt(i)` is a direct `get(i)`, O(1).
- `page(pageNumber, pageSize)` copies one slice into a new `ArrayList` and returns a [`Page`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/usecase/Page.java) record (`totalPages()`, `hasNext()`). A page past the end is empty, not an error.

Money is kept as `long` cents in the immutable [`CartItem`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/usecase/CartItem.java) record; totals use `Math.addExact`/`multiplyExact` so overflow fails loudly.

Core source: [`ArrayList.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/ArrayList.java), [`ListADT.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/ListADT.java).

## 6. Pitfalls / when NOT to use

- Frequent inserts or removals at the front or middle: every one shifts up to n elements. Use a [linked list](linked-list.md) or a [queue](queue.md) instead.
- Looking up by value is O(n) (the cart scans for a SKU). For large collections keyed by id, use a [hash table](hash-table.md).
- Capacity can exceed size after growth or removals; call `trimToSize()` if memory matters.
- Not thread-safe; do not modify while iterating (use index loops or collect first).

## 7. Run it

```bash
./gradlew test --tests ArrayListTest
./gradlew test --tests ArrayListBehaviourTest
./gradlew test --tests ShoppingCartTest

# demo (the project's `run` task only starts App, so run the Main class directly)
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.list.arraylist.usecase.ShoppingCartMain
```
