# Binary Search Tree

## 1. Real-world problem

- **Product catalog:** "laptops between 500 and 900", "the best thing I can get for 300". A hash table finds by SKU but cannot answer price questions, and scanning every product per query is O(n).
- **Leaderboard:** scores arrive constantly, the "top 10" screen is read far more often than it changes, and re-sorting on every read is wasteful.

Both need an always-sorted collection with cheap updates and ordered queries.

## 2. Structure and why it fits

Every node's left subtree holds smaller elements and its right subtree larger ones, so an in-order walk is ascending order. Elements are unique, non-null and `Comparable`.

```mermaid
classDiagram
    class TreeADT~T~ {
        <<interface>>
        add(T) boolean
        remove(T) boolean
        contains(T) boolean
        floor(T) Optional
        ceiling(T) Optional
        lower(T) Optional
        higher(T) Optional
        range(T, T) ArrayList
        largest(int) ArrayList
        traverse(TreeTraversalOrder) Iterator
    }
    class BinarySearchTree~T~ {
        -Node root
        +findMin() T
        +findMax() T
    }
    class ProductCatalog {
        -TreeADT byPrice
        -HashTableADT bySku
    }
    class Leaderboard {
        -TreeADT ranking
        -HashTableADT bestByPlayer
    }
    TreeADT <|.. BinarySearchTree
    ProductCatalog o-- BinarySearchTree
    Leaderboard o-- BinarySearchTree
```

## 3. How it works

- **Unbalanced, no rotations.** Height is O(log n) for varied insertion order but O(n) for sorted input (every node a right child). Every operation is cost O(h).
- **Iterative everywhere,** so a degenerate tree of millions of nodes cannot overflow the call stack. Traversals use the repository's `ArrayBasedStack` / `LinkedListQueue`.
- **`add`** walks down comparing; an equal element returns `false`. **`remove`** has three cases: a node with 0 or 1 child is replaced by that child via `replaceChild`; with two children its payload is overwritten by the in-order successor (leftmost node of the right subtree), which is then unlinked.
- **Nearest-neighbour queries** remember the best candidate while descending:

```java
// floor: greatest element <= x
if (cmp == 0) return Optional.of(curr.data);
if (cmp < 0) curr = curr.left;
else { best = curr; curr = curr.right; }
```

`ceiling` is the mirror image; `lower` and `higher` are the strict variants. All return `Optional`.
- **`range(from, to)`** (inclusive, ascending) is an in-order walk with a stack that skips subtrees entirely below `from` and stops at the first element above `to`, giving O(h + k). `from > to` throws `IllegalArgumentException`.
- **`largest(n)`** takes the first n elements of a `REVERSE_IN_ORDER` traversal (right, node, left): O(h + n). Negative n throws.
- **Traversals:** `TreeTraversalOrder` is `PRE_ORDER`, `IN_ORDER` (default `iterator()`), `REVERSE_IN_ORDER`, `POST_ORDER`, `LEVEL_ORDER`. Iterators are fail-fast through `modificationCount`.

## 4. Complexity

h = height, k = result size.

| Operation | Cost |
|---|---|
| `add`, `remove`, `contains`, `floor`, `ceiling`, `lower`, `higher`, `findMin`, `findMax` | O(h) |
| `range(from, to)` | O(h + k) |
| `largest(n)` | O(h + n) |
| `height()`, full traversal, `toString` | O(n) |
| `size`, `isEmpty` | O(1) |

h is about log n for random order, up to n for sorted input.

## 5. Use-case walkthrough

**Product catalog** - [`ProductCatalog.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/ProductCatalog.java) keeps a tree of [`PriceKey`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/PriceKey.java) (ordered by price, then SKU so equal prices stay distinct) plus a hash table `bySku` for O(1) lookup and removal.

- `searchByPrice(min, max)` calls `range(PriceKey.lowestAt(min), PriceKey.highestAt(max))`. Sentinel keys (empty SKU sorts first, `null` SKU sorts last at that price) turn "price in [min, max]" into plain tree bounds.
- `bestWithinBudget(b)` is `floor(highestAt(b))`; `cheapestAtLeast(p)` is `ceiling(lowestAt(p))`.
- `add` rejects a duplicate SKU; `remove` updates both structures.

**Leaderboard** - [`Leaderboard.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/Leaderboard.java) orders [`ScoreEntry`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/ScoreEntry.java) by score (ties: alphabetically smaller name ranks higher), so the best entry is the tree maximum.

- `submit(player, score)` looks up the player's previous entry in the hash table; only a strictly better score removes the old entry and adds the new one.
- `top(n)` is `ranking.largest(n)`; `rankOf(player)` walks a reverse in-order traversal counting to the entry, O(rank).

Core source: [`BinarySearchTree.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/BinarySearchTree.java), [`TreeADT.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/TreeADT.java). The use cases pair the tree with a [hash table](hash-table.md): hash for identity, tree for order.

## 6. Pitfalls / when NOT to use

- **Not self-balancing:** inserting already-sorted data degrades every operation to O(n). Shuffle bulk loads or use a balanced tree if input order is adversarial.
- `compareTo` must be consistent with equality; two elements that compare equal are treated as duplicates and the second `add` returns `false`.
- Nulls are rejected with `NullPointerException`.
- If you only need exact lookup, a [hash table](hash-table.md) is faster and simpler.
- Modifying the tree during traversal throws `ConcurrentModificationException`; not thread-safe.

## 7. Run it

```bash
./gradlew test --tests BinarySearchTreeTest
./gradlew test --tests BinarySearchTreeOrderedQueriesTest
./gradlew test --tests TreeUseCasesTest

# demos
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.tree.BinarySearchTreeMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.tree.usecase.TreeScenarioMain
```
