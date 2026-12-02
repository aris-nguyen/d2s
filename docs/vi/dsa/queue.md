# Queue

## 1. Bài toán thực tế

Bộ phận hỗ trợ nhận ticket nhanh hơn tốc độ xử lý của nhân viên. Khách chờ lâu nhất phải được phục vụ trước (công bằng), nhân viên cần nhận việc trong thời gian hằng số, bộ nhớ ở cửa nhận việc phải có giới hạn, nhưng không được từ chối khách nào khi lượng ticket tăng đột biến.

## 2. Cấu trúc và lý do phù hợp

Hai cài đặt FIFO với đánh đổi khác nhau cùng dùng `QueueADT<T>`:

- `LinkedListQueue` - không giới hạn, mỗi phần tử một node.
- `CircularArrayQueue` - ring buffer có giới hạn, không cấp phát thêm sau khi khởi tạo.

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

## 3. Cách hoạt động

**LinkedListQueue** ủy quyền cho `DoublyLinkedList`: `enQueue` = `addLast`, `deQueue` = `removeFirst`, `peek` = `get(0)`. Cả hai đầu đều O(1) và không bao giờ từ chối phần tử (đổi lại bộ nhớ không có trần).

**CircularArrayQueue** lưu phần tử trong mảng cố định `Object[] ring` cùng chỉ số `head` và `size`. Vị trí đuôi không được lưu mà tính ra:

```java
ring[(head + size) % ring.length] = element;   // offer: ghi vào đuôi logic
...
head = (head + 1) % ring.length;               // deQueue: dời head, gán null ô cũ
```

- `offer(e)` trả về `false` khi đầy; `enQueue(e)` ném `IllegalStateException("Queue is full ...")`. Đây là điểm tạo back-pressure.
- Không phần tử nào bị dịch chuyển, nên mọi thao tác là O(1) trong trường hợp xấu nhất (không amortized, không resize).
- `deQueue` gán `null` cho ô vừa trống để đối tượng được thu hồi; `clear()` đặt lại `head` về 0.
- Duyệt đi qua `(head + visited) % length` từ đầu đến cuối và là fail-fast.

Cả hai queue ném `NoSuchElementException("Queue is empty")` từ `deQueue()`/`peek()` khi rỗng và cho phép phần tử `null`.

## 4. Độ phức tạp

| Thao tác | LinkedListQueue | CircularArrayQueue |
|---|---|---|
| `enQueue` / `offer` | O(1) | O(1) trường hợp xấu nhất |
| `deQueue`, `peek` | O(1) | O(1) trường hợp xấu nhất |
| `size`, `isEmpty` (`isFull`) | O(1) | O(1) |
| `clear` | O(n) | O(n) |
| Bộ nhớ | một node mỗi phần tử, không giới hạn | mảng cố định `capacity` |

## 5. Ví dụ sử dụng: bộ điều phối ticket

[`TicketDispatcher.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/usecase/TicketDispatcher.java) kết hợp cả hai queue để giữ nguyên thứ tự đến toàn cục:

1. `submit(customer, subject)` tạo [`Ticket`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/usecase/Ticket.java) với id tăng dần. Ticket chỉ vào ring nếu overflow rỗng và `intakeRing.offer(ticket)` thành công; ngược lại nó vào `overflow` (một `LinkedListQueue`). Kiểm tra overflow trước là quan trọng: ticket mới không được chen lên trước ticket đang chờ.
2. `dispatchNext(agent)` lấy từ ring, trả về [`Assignment`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/usecase/Assignment.java), rồi `refillIntake()` chuyển ticket từ overflow vào các ô ring vừa trống. Trả về `Optional.empty()` khi không có ticket nào chờ.
3. `peekNext()`, `waitingCount()` và `overflowCount()` cho biết trạng thái mà không thay đổi gì.

Constructor nhận `intakeCapacity` (tối thiểu 1). Mã nguồn chính: [`CircularArrayQueue.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/CircularArrayQueue.java), [`LinkedListQueue.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/queue/LinkedListQueue.java). `BinarySearchTree` cũng dùng `LinkedListQueue` cho duyệt theo tầng và `height()`.

## 6. Cạm bẫy / khi nào KHÔNG nên dùng

- `LinkedListQueue` không có trần bộ nhớ; producer chạy mất kiểm soát sẽ làm cạn heap. Ở rìa hệ thống nên dùng `CircularArrayQueue`.
- `CircularArrayQueue` có dung lượng cố định chọn từ đầu; caller phải xử lý `false` từ `offer` (hoặc exception từ `enQueue`).
- Queue thuần FIFO: không ưu tiên, không xóa ở giữa, không tìm kiếm. Cần những thứ đó thì dùng cấu trúc khác.
- Không thread-safe; buffer producer/consumer thật cần đồng bộ hóa bên ngoài.

## 7. Chạy thử

```bash
./gradlew test --tests LinkedListQueueTest
./gradlew test --tests CircularArrayQueueTest
./gradlew test --tests TicketDispatcherTest

# demo
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.queue.usecase.TicketDispatcherMain
```
