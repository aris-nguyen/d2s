# Command

## 1. Bài toán thực tế

Giỏ hàng cần undo/redo và nhật ký audit những gì người dùng đã làm. Nếu UI gọi thẳng `cart.addItem(...)` thì không có đối tượng nào đại diện cho "việc người dùng vừa làm", nên không có gì để hoàn tác, phát lại hay ghi log.

## 2. Ý định (Intent)

Đóng gói một yêu cầu thành đối tượng để có thể thực thi, hoàn tác, làm lại, xếp hàng và ghi log độc lập với nơi kích hoạt nó.

## 3. Cấu trúc

```mermaid
classDiagram
    class OrderCommand {
        <<interface>>
        +execute()
        +undo()
        +description() String
    }
    class AddItemCommand
    class CancelItemCommand
    class CartService {
        +addItem(Sku, int)
        +removeItem(Sku, int)
    }
    class Inventory {
        reserve(Sku, int)
        release(Sku, int)
    }
    class OrderCommandInvoker {
        -undoStack Deque
        -redoStack Deque
        +execute(OrderCommand)
        +undo() boolean
        +redo() boolean
        +auditLog() List~AuditEntry~
    }
    class AuditEntry {
        <<record>>
    }
    OrderCommand <|.. AddItemCommand
    OrderCommand <|.. CancelItemCommand
    AddItemCommand --> CartService
    CancelItemCommand --> CartService
    CartService --> Inventory
    OrderCommandInvoker o-- OrderCommand
    OrderCommandInvoker ..> AuditEntry
```

| Vai trò GoF | Class |
|---|---|
| Command | `OrderCommand` |
| ConcreteCommand | `AddItemCommand`, `CancelItemCommand` |
| Receiver | `CartService` (dựa trên `Inventory`) |
| Invoker | `OrderCommandInvoker` |
| Client | `CommandMain` |

```mermaid
sequenceDiagram
    participant U as Client
    participant I as OrderCommandInvoker
    participant K as AddItemCommand
    participant S as CartService
    U->>I: execute(command)
    I->>K: execute()
    K->>S: addItem(sku, qty)
    I->>I: undoStack.push, redoStack.clear
    U->>I: undo()
    I->>K: undo()
    K->>S: removeItem(sku, qty)
```

## 4. Phân tích cài đặt

Mỗi command giữ receiver và tham số của nó, đồng thời cài đặt phép nghịch đảo chính xác trong `undo()`:

```java
public void execute() { cart.addItem(sku, quantity); }
public void undo()    { cart.removeItem(sku, quantity); }
```

`CancelItemCommand` là bản đối xứng (execute thì xóa, undo thì thêm lại). Cả hai kiểm tra `quantity` ngay khi khởi tạo qua `Inventory.requirePositive`, nên command không hợp lệ không bao giờ lọt vào stack.

Invoker giữ hai `Deque`. Command chỉ được đẩy vào undo stack sau khi chạy thành công, và mỗi lần `execute` mới sẽ xóa redo stack:

```java
public void execute(OrderCommand command) {
    run(command, Action.EXECUTED);
    undoStack.push(command);
    redoStack.clear();
}
```

Lỗi được ghi audit rồi ném lại: nếu `command.execute()` ném exception, một `AuditEntry` với `Action.FAILED` được ghi và command không được push. `undo()` dùng `peek` trước và chỉ `pop` sau khi `command.undo()` thành công, nên undo lỗi vẫn giữ các stack nhất quán. Thời gian lấy từ `Clock` được inject, giúp timestamp trong audit dễ test.

## 5. Ví dụ sử dụng

Từ `CommandMain`:

```java
CartService cart = new CartService(new Inventory(Map.of(laptop, 10, phone, 20)));
OrderCommandInvoker invoker = new OrderCommandInvoker();

invoker.execute(new AddItemCommand(cart, laptop, 2));
invoker.execute(new AddItemCommand(cart, phone, 3));
invoker.undo();   // bỏ 3 điện thoại, tồn kho về lại 20
invoker.redo();   // thêm lại
invoker.auditLog().forEach(System.out::println);
```

Audit log in ra các dòng `EXECUTED`, `EXECUTED`, `UNDONE`, `REDONE` kèm `description()` của từng command.

## 6. Đánh đổi, cạm bẫy

- Mỗi thao tác một class sinh nhiều boilerplate; với việc đơn giản có thể dùng command bằng lambda, nhưng sẽ mất `description()` và `undo()` có nghĩa.
- Undo chỉ đúng khi phép nghịch đảo chính xác. Ở đây `Inventory.reserve/release` giữ tồn kho đối xứng; với tác dụng phụ bên ngoài (email, thanh toán) cần hành động bù (compensating action).
- Command giữ tham chiếu tới receiver, nên undo stack sống lâu sẽ giữ đối tượng. Stack ở đây không giới hạn kích thước; hãy đặt giới hạn khi dùng thật.
- Invoker không thread-safe.
- KHÔNG dùng khi không cần undo, xếp hàng, ghi log hay gọi từ xa; gọi phương thức trực tiếp đơn giản hơn.
- Liên quan: Memento (khôi phục trạng thái thay vì đảo ngược thao tác), Chain of Responsibility, Strategy, Composite (macro command).

## 7. Mã nguồn và test

- Mã nguồn: [`command/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/command/)
- Demo: [`CommandMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/command/CommandMain.java)
- Test: [`CommandTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/command/CommandTest.java)

```bash
./gradlew test --tests CommandTest
```
