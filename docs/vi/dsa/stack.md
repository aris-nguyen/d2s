# Stack

## 1. Bài toán thực tế

- **Undo/redo trong trình soạn thảo:** thao tác gần nhất phải được hoàn tác trước, và các thao tác đã undo phải phát lại được theo thứ tự ngược.
- **Kiểm tra dấu ngoặc:** trong `{ [ ( ) ] }`, mỗi dấu đóng phải khớp với dấu mở gần nhất chưa được đóng.

Cả hai chỉ đụng tới phần tử mới nhất: vào sau, ra trước (LIFO).

## 2. Cấu trúc và lý do phù hợp

`ArrayBasedStack<T>` bọc [`ArrayList`](arraylist.md) của repo; đuôi danh sách chính là đỉnh stack. Push/pop ở đuôi không cần dịch chuyển phần tử.

```mermaid
classDiagram
    class StackADT~T~ {
        <<interface>>
        push(T)
        pop() T
        top() T
        size() int
        isEmpty() boolean
        clear()
    }
    class ArrayBasedStack~T~ {
        -ArrayList elements
    }
    class UndoManager {
        -StackADT undoStack
        -StackADT redoStack
        +run(EditCommand)
        +undo()
        +redo()
    }
    class EditCommand {
        <<interface>>
        execute()
        undo()
        description() String
    }
    class BracketValidator {
        +validate(String) Result
        +isBalanced(String) boolean
    }
    StackADT <|.. ArrayBasedStack
    UndoManager o-- StackADT
    UndoManager ..> EditCommand
    BracketValidator ..> StackADT
    EditCommand <|.. InsertText
    EditCommand <|.. DeleteText
```

## 3. Cách hoạt động

- `push` là `elements.addLast`, `pop` là `elements.removeLast`, `top` là `get(size - 1)`.
- `pop()` và `top()` trên stack rỗng ném `NoSuchElementException("Stack is empty")`. Cho phép phần tử `null`.
- Duyệt từ đáy lên đỉnh và là fail-fast (chính là iterator của danh sách nền).
- `new ArrayBasedStack<>(initialCapacity)` cấp sẵn mảng nền.

```java
StackADT<String> s = new ArrayBasedStack<>();
s.push("a"); s.push("b");
s.top();  // "b", không bị xóa
s.pop();  // "b"
```

**Bất biến của undo/redo.** `UndoManager.run(cmd)` thực thi lệnh, push vào `undoStack` rồi xóa `redoStack` (thao tác mới làm mất nhánh redo). `undo()` xem đỉnh, gọi `command.undo()`, và chỉ sau đó mới pop rồi push sang `redoStack`; nếu lệnh ném lỗi thì hai stack không đổi. `redo()` làm ngược lại. `run` không ghi nhận gì nếu `execute()` ném lỗi.

**Thuật toán ngoặc.** Quét trái sang phải; push dấu mở kèm chỉ số; gặp dấu đóng thì pop và so sánh. Lỗi báo chỉ số vi phạm: dấu đóng thừa khi stack rỗng, không khớp (`"([)]"`), hoặc dấu mở chưa đóng còn sót cuối chuỗi. Ký tự khác bị bỏ qua.

## 4. Độ phức tạp

| Thao tác | Chi phí |
|---|---|
| `push` | amortized O(1) (thỉnh thoảng resize O(n)) |
| `pop`, `top`, `size`, `isEmpty` | O(1) |
| `clear`, duyệt toàn bộ | O(n) |
| `BracketValidator.validate` | O(n) thời gian, O(d) bộ nhớ (d = độ sâu lồng tối đa) |
| `UndoManager.undo` / `redo` | O(1) cộng chi phí của chính lệnh |

## 5. Ví dụ sử dụng

**Undo** - [`UndoManager.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/UndoManager.java) làm việc với mọi [`EditCommand`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/EditCommand.java) (mẫu Command). [`InsertText`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/InsertText.java) và [`DeleteText`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/DeleteText.java) sửa một [`TextDocument`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/TextDocument.java). `nextUndoDescription()` trả về nhãn cho menu "Undo ..."; `undo()`/`redo()` ném `IllegalStateException` khi không có gì để làm.

**Dấu ngoặc** - [`BracketValidator.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/usecase/BracketValidator.java):

```java
BracketValidator.Result r = BracketValidator.validate("a[(b)}");
// r.valid() == false, r.errorIndex() là vị trí của '}', r.message() giải thích lỗi
BracketValidator.isBalanced("{[()]}"); // true
```

Một biến đếm đơn thuần không phân biệt được `"([)]"` và `"([])"`; stack thì được vì thứ tự quan trọng.

Mã nguồn chính: [`ArrayBasedStack.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/ArrayBasedStack.java), [`StackADT.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/stack/StackADT.java). Stack cũng được dùng trong [`BinarySearchTree`](binary-search-tree.md) cho các phép duyệt không đệ quy.

## 6. Cạm bẫy / khi nào KHÔNG nên dùng

- Chỉ truy cập được đỉnh; cần phần tử cũ nhất hoặc truy cập ngẫu nhiên thì dùng [queue](queue.md) hoặc [list](arraylist.md).
- Tăng không giới hạn: lịch sử undo không tự thu nhỏ. Hãy tự giới hạn `undoDepth()` nếu số thao tác không có trần.
- Đừng push/pop khi đang duyệt stack (iterator fail-fast).
- Stack không tự làm lệnh đảo ngược được; `EditCommand.undo()` phải đảo đúng những gì `execute()` đã làm.

## 7. Chạy thử

```bash
./gradlew test --tests ArrayBasedStackTest
./gradlew test --tests ArrayBasedStackBehaviourTest
./gradlew test --tests UndoManagerTest
./gradlew test --tests BracketValidatorTest

# demo
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.stack.usecase.StackMain
```
