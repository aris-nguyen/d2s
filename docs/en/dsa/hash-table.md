# Hash Table

## 1. Real-world problem

- **Session store:** every web request carries a session id that must resolve to a session in O(1), while users log in and out all day.
- **Word counter:** count every distinct word in a stream of text in one pass; the number of distinct words is unknown up front.
- **SKU index:** "how many units of ABC-1234 are on hand?" among hundreds of thousands of products.

All three are "find, store or delete by key" with no need for ordering.

## 2. Structure and why it fits

`HashTableADT<K, V>` is the shared dictionary contract. Two families implement it:

- `SeparateChainingHashTable` - each bucket owns a `DoublyLinkedList` of nodes.
- `OpenAddressingHashTable` - entries live in two parallel arrays; collisions are resolved by probing, driven by a `ProbingStrategy` and a `CapacityPolicy`.

```mermaid
classDiagram
    class HashTableADT~K,V~ {
        <<interface>>
        insert(K, V) V
        get(K) V
        has(K) boolean
        remove(K) V
        merge(K, V, BinaryOperator) V
        keys() ArrayList
        values() ArrayList
    }
    class SeparateChainingHashTable
    class OpenAddressingHashTable
    class ProbingStrategy~K~ {
        <<interface>>
        offset(K, int, int) long
    }
    class CapacityPolicy {
        <<interface>>
        adjustCapacity(int) int
        initialCapacity(int) int
    }
    HashTableADT <|.. SeparateChainingHashTable
    HashTableADT <|.. OpenAddressingHashTable
    OpenAddressingHashTable --> ProbingStrategy
    OpenAddressingHashTable --> CapacityPolicy
    ProbingStrategy <|.. LinearProbe
    ProbingStrategy <|.. QuadraticProbe
    ProbingStrategy <|.. DoubleHashingProbingStrategy
    CapacityPolicy <|.. LinearProbingCapacityPolicy
    CapacityPolicy <|.. PowerOfTwoCapacityPolicy
    CapacityPolicy <|.. PrimeCapacityPolicy
```

Contract: keys are non-null (`NullPointerException`), need consistent `equals`/`hashCode`, and must not be mutated while stored. Values may be `null`, so use `has(key)` to distinguish "absent". Iterators are fail-fast.

## 3. How it works

**Index:** `hashCodeToIndex` = `(hash & 0xFFFFFFFFL) % capacity` (never negative).

**Separate chaining.** Defaults: capacity 10, load factor 0.5. `insert` finds an existing node (update value) or appends to the bucket's list. When `size > capacity * loadFactor` the capacity doubles and every node is redistributed (amortized O(1)); removal never shrinks the table. Load factors above 1 are legal.

**Open addressing.** Probe `i` visits `(home + probe.offset(key, i, capacity)) mod capacity`:

| Strategy (factory) | offset | Capacity policy | Why |
|---|---|---|---|
| `createLinear(step)` | `i * step` | `LinearProbingCapacityPolicy`: keep `gcd(capacity, step) == 1` | cache friendly, but primary clustering |
| `createQuadratic()` | `(i^2 + i) / 2` (triangular) | `PowerOfTwoCapacityPolicy` | visits every slot on power-of-two sizes |
| `createDoubleHashing()` | `i * step(key)`, second hash forced coprime with capacity | `PrimeCapacityPolicy` | different keys get different sequences, no clustering |

```java
HashTableADT<String, Integer> t = OpenAddressingHashTableFactory
        .<String, Integer>createDoubleHashing().capacity(16).loadFactor(0.5f).build();
t.merge("apple", 1, Integer::sum);   // counter idiom
```

Key invariants:

- **Tombstones:** `remove` marks the slot with a private `TOMBSTONE` object instead of emptying it, so other keys' probe sequences are not cut. `find` skips tombstones but remembers the first one; `insert` reuses it.
- **`used` vs `size`:** `used` counts live entries plus tombstones and is what the load threshold is compared with. A fresh slot that would push `used` past `capacity * loadFactor` triggers `rebuild`; recycling a tombstone does not.
- **Rebuild:** it grows via `capacityPolicy.adjustCapacity` when at least half of the threshold is live entries; otherwise it rehashes at the same capacity just to purge tombstones, so insert/remove churn does not slow the table forever.
- The builder validates `loadFactor` in (0, 1] and rounds the initial capacity up to a size valid for the policy (default 7, minimum 2). `capacity` growth beyond 2^30 throws `IllegalStateException`.

## 4. Complexity

| Operation | Expected | Worst |
|---|---|---|
| `insert`, `get`, `has`, `remove`, `merge` | O(1) (chaining: O(1 + load factor)) | O(n) (chaining, all keys collide); O(capacity) (open addressing) |
| resize / rebuild | O(n) (amortized O(1) per insert) | - |
| `keys`, `values`, iteration | O(capacity + n) | - |
| `clear` | O(capacity) | - |

## 5. Use-case walkthrough

Package [`hashtable/usecase`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/); each class picks the table that matches its workload:

- [`SessionStore`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/SessionStore.java) - **double hashing**: heavy insert/remove churn and similar-looking ids. `open` rejects an id collision, `find` returns `Optional<Session>`, `close` removes, `closeAllFor(userId)` iterates a `values()` snapshot because removing during iteration would fail fast.
- [`WordFrequencyCounter`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/WordFrequencyCounter.java) - **separate chaining**: unknown, growing key set and nothing is ever deleted. `add` lower-cases and splits text, then `counts.merge(token, 1, Integer::sum)`; `countOf` uses `getOrDefault`; `top(n)` sorts by count desc then word.
- [`SkuInventoryIndex`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/SkuInventoryIndex.java) - **quadratic probing**: small immutable `StockItem` records in flat arrays; `discontinue` leaves tombstones that later inserts reuse. `reserve` throws `InsufficientStockException`; `lowStock(threshold)` scans `values()` in O(capacity). Keys are validated [`Sku`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/Sku.java) records (`ABC-1234`).

Core source: [`SeparateChainingHashTable.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/separatechaining/SeparateChainingHashTable.java), [`OpenAddressingHashTable.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/OpenAddressingHashTable.java), [`OpenAddressingHashTableFactory.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/OpenAddressingHashTableFactory.java), [`probing/`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/probing/), [`capacity/`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/capacity/).

## 6. Pitfalls / when NOT to use

- No ordering: `keys()` follow bucket/slot order, not insertion or sorted order. For "nearest", "between" or "top N" use a [binary search tree](binary-search-tree.md).
- Mutating a key after insertion (or a bad `hashCode`) makes entries unreachable or degrades to O(n).
- Pairing a probing strategy with the wrong capacity (for example quadratic on a non-power-of-two) can miss slots; use the factory pairings.
- Open addressing needs load factor below 1 and tombstones inflate load; chaining uses more memory per entry.
- Do not modify the table while iterating it; take a `keys()`/`values()` snapshot first.
- Not thread-safe.

## 7. Run it

```bash
./gradlew test --tests HashTableBehaviourTest
./gradlew test --tests SeparateChainingHashTableTest
./gradlew test --tests LinearProbingHashTableTest
./gradlew test --tests QuadraticProbingHashTableTest
./gradlew test --tests DoubleHashingHashTableTest
./gradlew test --tests HashTableUseCasesTest

# demos
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.hashtable.usecase.HashTableScenarioMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.hashtable.separatechaining.SeparateChainingHashTableMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.OpenAddressingHashTableMain
```
