# Linked List (đơn và đôi)

## 1. Bài toán thực tế

- **Hàng đợi phát nhạc:** bài hát được lấy từ đầu, thêm vào cuối ("add to queue") hoặc chèn lên đầu ("play next"). Không ai hỏi "bài số 47".
- **Lịch sử trình duyệt:** một dãy trang với con trỏ "bạn đang ở đây" di chuyển lùi/tiến, và khi mở trang mới thì các trang phía trước bị bỏ đi.

Cả hai cần sửa rẻ tại vị trí đã biết, không dịch chuyển hay đổi kích thước mảng.

## 2. Cấu trúc và lý do phù hợp

Mỗi phần tử nằm trong một node riêng. Node của `SinglyLinkedList` có `data` và `next`; node của `DoublyLinkedList` có thêm `prev`. Cả hai giữ `head`, `tail`, `size` và `modCount`.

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

Đơn: một con trỏ mỗi node, chỉ đi tiến. Đôi: hai con trỏ nên có thể gỡ node hoặc bước qua node theo cả hai chiều trong O(1).

## 3. Cách hoạt động

- **Con trỏ tail:** `SinglyLinkedList.addLast` là O(1) vì chỉ cần `tail.next = node; tail = node`. Trường hợp danh sách rỗng đặt cả `head` lẫn `tail`.
- **`removeLast` của danh sách đơn là O(n):** node không với tới được node đứng trước, nên `nodeAt(size - 2)` phải đi từ đầu. Đây là lý do chính để chọn danh sách đôi nếu cần xóa ở cuối.
- **`nodeAt(index)` của danh sách đôi** bắt đầu từ head khi `index < size / 2`, ngược lại từ tail, nên không bao giờ đi quá n/2 node.
- **Gỡ node** sẽ xóa `data` và các liên kết của node bị loại để GC thu hồi (`clear()` làm tương tự cho cả danh sách).
- **Fail-fast:** thay đổi cấu trúc tăng `modCount`; iterator ném `ConcurrentModificationException` nếu nó đổi.

Danh sách đôi có thêm `Cursor` để bước sang node lân cận trong O(1) thay vì phải tra theo chỉ số ở mỗi bước:

```java
DoublyLinkedList<String> list = new DoublyLinkedList<>();
list.addLast("a"); list.addLast("b"); list.addLast("c");
DoublyLinkedList<String>.Cursor c = list.cursorAtLast();
c.moveToPrevious();        // "b"
c.truncateAfter();         // xóa "c", trả về 1 (O(k))
c.insertAfterAndMove("d"); // O(1): danh sách là a, b, d, cursor đứng ở "d"
```

Chỉnh sửa thông qua cursor vẫn giữ cursor hợp lệ. Mọi thay đổi cấu trúc khác làm nó mất hiệu lực và lần gọi tiếp theo ném `ConcurrentModificationException`. `cursorAtFirst()`/`cursorAtLast()` ném `IllegalStateException` khi danh sách rỗng; đi quá hai đầu ném `NoSuchElementException`.

## 4. Độ phức tạp

| Thao tác | Đơn | Đôi |
|---|---|---|
| `addFirst`, `removeFirst`, `size`, `isEmpty` | O(1) | O(1) |
| `addLast` | O(1) | O(1) |
| `removeLast` | O(n) | O(1) |
| `get`, `set`, `add(i, e)`, `removeAt` | O(n) | O(min(i, n-i)), xấu nhất O(n) |
| `indexOf`, `contains`, `remove(Object)` | O(n) | O(n) |
| `clear` | O(n) | O(n) |
| Di chuyển cursor / `insertAfterAndMove` | - | O(1) |
| `Cursor.truncateAfter()` | - | O(k) với k node bị xóa |

## 5. Ví dụ sử dụng

**Playlist (đơn)** - [`Playlist.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/singly/usecase/Playlist.java) giữ `upNext` là một `SinglyLinkedList<Track>`:

- `enqueue(track)` là `addLast`; `playNext(track)` là `addFirst`; đều O(1).
- `advance()` dùng `removeFirst()`. Khi bật repeat-all, bài vừa phát xong được `addLast` vào cuối trước.
- `skipTo(track)` kiểm tra `contains`, rồi bỏ các bài ở đầu đến khi bài đích đứng đầu; `remainingSeconds()` duyệt cả danh sách. Cả hai O(n).

**Lịch sử trình duyệt (đôi)** - [`BrowserHistory.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/doubly/usecase/BrowserHistory.java) giữ một `DoublyLinkedList<HistoryEntry>` và một `Cursor`:

- `back()` / `forward()` là `moveToPrevious()` / `moveToNext()`, trả về `Optional.empty()` ở hai đầu.
- `visit(page)` chạy `cursor.truncateAfter()` rồi `cursor.insertAfterAndMove(page)`. Nếu lịch sử vượt `maxEntries`, nó `removeFirst()` trang cũ nhất và mở lại cursor bằng `cursorAtLast()`, vì việc xóa ở đầu đã làm cursor mất hiệu lực.

Mã nguồn chính: [`SinglyLinkedList.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/singly/SinglyLinkedList.java), [`DoublyLinkedList.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/linkedlist/doubly/DoublyLinkedList.java).

## 6. Cạm bẫy / khi nào KHÔNG nên dùng

- Truy cập ngẫu nhiên theo chỉ số là O(n); [ArrayList](arraylist.md) tốt hơn nhiều cho dữ liệu đọc nhiều theo vị trí.
- Mỗi phần tử một node trên heap nên tốn bộ nhớ hơn và cache kém hơn mảng.
- `removeLast` của `SinglyLinkedList` là tuyến tính; đừng dùng đuôi của nó làm đỉnh stack.
- Đừng trộn cursor với sửa trực tiếp danh sách (ngoài các thao tác qua cursor); cursor sẽ fail-fast.
- Nếu chỉ cần FIFO hoặc LIFO, hãy dùng [queue](queue.md) hoặc [stack](stack.md).

## 7. Chạy thử

```bash
./gradlew test --tests SinglyLinkedListTest
./gradlew test --tests DoublyLinkedListTest
./gradlew test --tests LinkedListBehaviourTest
./gradlew test --tests PlaylistTest
./gradlew test --tests BrowserHistoryTest

# demo (build một lần, rồi chạy trực tiếp class Main)
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.list.linkedlist.singly.usecase.PlaylistMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.list.linkedlist.doubly.usecase.BrowserHistoryMain
```
