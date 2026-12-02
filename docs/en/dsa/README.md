# Data Structures (dsa)

Hand-written, tested Java 21 implementations of core data structures, each with a real-world use case. Source lives under [`app/src/main/java/io/github/arisnguyen/d2s/dsa`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/). Vietnamese version: [docs/vi/dsa](../../vi/dsa/README.md).

| Structure | One-line summary | Page |
|---|---|---|
| ArrayList | Resizable array: O(1) indexed reads, used for a shopping cart with pagination. | [arraylist.md](arraylist.md) |
| Linked list | Singly (playlist queue) and doubly (browser history with cursor) node chains. | [linked-list.md](linked-list.md) |
| Stack | LIFO on an array: editor undo/redo and bracket validation. | [stack.md](stack.md) |
| Queue | FIFO as linked list or fixed ring buffer: support-ticket dispatcher. | [queue.md](queue.md) |
| Hash table | Separate chaining and open addressing (linear, quadratic, double hashing): sessions, word counts, SKU index. | [hash-table.md](hash-table.md) |
| Binary search tree | Sorted set with floor/ceiling/range/largest: price search and leaderboard. | [binary-search-tree.md](binary-search-tree.md) |

## Complexity at a glance

n = size, h = tree height, k = result size. "Expected" assumes a good hash function.

| Structure | Access by index / key | Insert | Remove | Search by value | Notes |
|---|---|---|---|---|---|
| ArrayList | O(1) | O(1) amortized at end; O(n) elsewhere | O(1) at end; O(n) elsewhere | O(n) | growth 1.5x |
| SinglyLinkedList | O(n) | O(1) at head/tail | O(1) head; O(n) tail/middle | O(n) | `removeLast` is O(n) |
| DoublyLinkedList | O(min(i, n-i)) | O(1) at both ends | O(1) at both ends | O(n) | O(1) cursor moves |
| Stack (`ArrayBasedStack`) | top: O(1) | `push` amortized O(1) | `pop` O(1) | - | LIFO |
| LinkedListQueue | `peek` O(1) | O(1) | O(1) | - | unbounded |
| CircularArrayQueue | `peek` O(1) | O(1) worst case | O(1) worst case | - | bounded, `offer` returns false when full |
| Hash table (both kinds) | expected O(1), worst O(n) | expected O(1) amortized | expected O(1) | - | unordered; resize doubles |
| BinarySearchTree | O(h) | O(h) | O(h) | O(h) | `range` O(h + k); unbalanced, h up to n |

## Running things

```bash
./gradlew test                      # whole suite
./gradlew test --tests <TestClass>  # one class, e.g. ArrayListTest
./gradlew classes
java -cp app/build/classes/java/main <fully.qualified.MainClass>   # demos; `./gradlew run` only starts App
```
