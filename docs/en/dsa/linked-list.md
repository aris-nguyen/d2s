# Linked List (singly and doubly)

## 1. Real-world problem

- **Music play queue:** songs are taken from the front, appended at the back ("add to queue") or pushed to the front ("play next"). Nobody asks for "song #47".
- **Browser history:** a line of pages with a "you are here" marker that moves back and forward, and visiting a new page throws away the forward pages.

Both need cheap edits at known positions and no shifting or resizing.

## 2. Structure and why it fits

Each element lives in its own node. `SinglyLinkedList` nodes hold `data` and `next`; `DoublyLinkedList` nodes also hold `prev`. Both keep `head`, `tail`, `size` and `modCount`.

```mermaid
classDiagram
    class ListADT~T~ {
        <<interface>>
    }
    class LinkedListADT~T~ {
        <<interface>>
    }
    class SinglyLinkedList~T~ {
        -Node head
        -Node tail
    }
    class DoublyLinkedList~T~ {
        -Node head
        -Node tail
        +cursorAtFirst() Cursor
        +cursorAtLast() Cursor
    }
    class Cursor {
        +current() T
        +moveToPrevious() T
        +moveToNext() T
        +insertAfterAndMove(T)
        +truncateAfter() int
    }
    class Playlist
    class BrowserHistory
    ListADT <|-- LinkedListADT
    LinkedListADT <|.. SinglyLinkedList
    LinkedListADT <|.. DoublyLinkedList
    DoublyLinkedList *-- Cursor
    Playlist o-- SinglyLinkedList
    BrowserHistory o-- DoublyLinkedList
```

Singly: one pointer per node, forward only. Doubly: two pointers, so a node can be unlinked or stepped over in both directions in O(1).

## 3. How it works

- **Tail pointer:** `SinglyLinkedList.addLast` is O(1) because it does `tail.next = node; tail = node`. Empty-list cases set both `head` and `tail`.
- **`removeLast` on a singly list is O(n):** a node cannot reach its predecessor, so `nodeAt(size - 2)` walks the list. This is the main reason to choose the doubly variant if you remove from the back.
- **Doubly `nodeAt(index)`** starts from the head when `index < size / 2`, otherwise from the tail, so it never walks more than n/2 nodes.
- **Unlinking** clears the removed node's `data` and links so it can be collected (`clear()` does the same for the whole list).
- **Fail-fast:** structural changes bump `modCount`; iterators throw `ConcurrentModificationException` if it changed.

The doubly list adds a `Cursor` so a caller can step to neighbours in O(1) instead of paying an indexed lookup per step:

```java
DoublyLinkedList<String> list = new DoublyLinkedList<>();
list.addLast("a"); list.addLast("b"); list.addLast("c");
DoublyLinkedList<String>.Cursor c = list.cursorAtLast();
c.moveToPrevious();      // "b"
c.truncateAfter();       // removes "c", returns 1 (O(k))
c.insertAfterAndMove("d"); // O(1): list is now a, b, d, cursor on "d"
```

Edits made through the cursor keep it valid. Any other structural change invalidates it and the next call throws `ConcurrentModificationException`. `cursorAtFirst()`/`cursorAtLast()` throw `IllegalStateException` on an empty list; moving past either end throws `NoSuchElementException`.

## 4. Complexity

| Operation | Singly | Doubly |
|---|---|---|
| `addFirst`, `removeFirst`, `size`, `isEmpty` | O(1) | O(1) |
| `addLast` | O(1) | O(1) |
| `removeLast` | O(n) | O(1) |
| `get`, `set`, `add(i, e)`, `removeAt` | O(n) | O(min(i, n-i)), O(n) worst |
| `indexOf`, `contains`, `remove(Object)` | O(n) | O(n) |
| `clear` | O(n) | O(n) |
| Cursor move / `insertAfterAndMove` | - | O(1) |
| `Cursor.truncateAfter()` | - | O(k) for k removed |

## 5. Use-case walkthrough

**Playlist (singly)** - [`Playlist.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/singly/usecase/Playlist.java) holds `upNext` as a `SinglyLinkedList<Track>`:

- `enqueue(track)` is `addLast`; `playNext(track)` is `addFirst`; both O(1).
- `advance()` takes `removeFirst()`. With repeat-all on, the finished track is first appended with `addLast`.
- `skipTo(track)` checks `contains`, then drops front tracks until the target is first; `remainingSeconds()` iterates the list. Both O(n).

**Browser history (doubly)** - [`BrowserHistory.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/doubly/usecase/BrowserHistory.java) holds a `DoublyLinkedList<HistoryEntry>` and one `Cursor`:

- `back()` / `forward()` are `moveToPrevious()` / `moveToNext()`, returning `Optional.empty()` at either end.
- `visit(page)` runs `cursor.truncateAfter()` then `cursor.insertAfterAndMove(page)`. If the history exceeds `maxEntries`, it `removeFirst()`s the oldest page and re-opens the cursor with `cursorAtLast()`, because removing from the head invalidated it.

Core source: [`SinglyLinkedList.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/singly/SinglyLinkedList.java), [`DoublyLinkedList.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/doubly/DoublyLinkedList.java).

## 6. Pitfalls / when NOT to use

- Random access by index is O(n); an [ArrayList](arraylist.md) is far better for read-heavy, position-based data.
- One heap node per element means more memory and worse cache locality than an array.
- `removeLast` on `SinglyLinkedList` is linear; do not use it as a stack top from the tail.
- Do not mix cursor use with direct list edits (other than through the cursor); the cursor will fail fast.
- If you only need FIFO or LIFO behaviour, use the [queue](queue.md) or [stack](stack.md) wrappers.

## 7. Run it

```bash
./gradlew test --tests SinglyLinkedListTest
./gradlew test --tests DoublyLinkedListTest
./gradlew test --tests LinkedListBehaviourTest
./gradlew test --tests PlaylistTest
./gradlew test --tests BrowserHistoryTest

# demos (build once, then run the Main class directly)
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.usecase.PlaylistMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.usecase.BrowserHistoryMain
```
