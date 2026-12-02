# Memento

## 1. Bài toán thực tế

Trình soạn thảo cần undo/redo và các phiên bản có tên ("first draft", "added search"). Nếu lộ các trường của editor để lớp lịch sử sao chép và khôi phục thì phá vỡ đóng gói, còn nếu cho phép bên ngoài sửa phiên bản đã lưu thì lịch sử bị hỏng.

## 2. Ý định (Intent)

Chụp lại và đưa ra ngoài trạng thái nội bộ của một đối tượng mà không phá vỡ đóng gói, để sau này khôi phục đối tượng về trạng thái đó.

## 3. Cấu trúc

```mermaid
classDiagram
    class Editor {
        -title String
        -content String
        -cursor int
        +snapshot(String) Memento
        +restore(Memento)
    }
    class Memento {
        <<interface>>
        +version() int
        +label() String
        +savedAt() Instant
    }
    class State {
        <<private record>>
        title, content, cursor
    }
    class History {
        -versions List
        -current int
        +commit(Memento)
        +undo() Optional
        +redo() Optional
    }
    class EditorSession {
        +commit(String) Memento
        +undo() boolean
        +redo() boolean
    }
    Editor ..> Memento : creates
    Memento <|.. State
    Editor +-- State
    History o-- Memento
    EditorSession --> Editor
    EditorSession --> History
```

| Vai trò GoF | Class |
|---|---|
| Originator | `Editor` |
| Memento | `Memento` (interface hẹp công khai), cài đặt bởi record private `Editor.State` |
| Caretaker | `History`, được điều khiển bởi `EditorSession` |

## 4. Phân tích cài đặt

Ý tưởng chính là tách giao diện hẹp/rộng. Code bên ngoài chỉ thấy `Memento` với metadata (`version`, `label`, `savedAt`). Trạng thái thật nằm trong record lồng private mà chỉ `Editor` đọc được:

```java
public Memento snapshot(String label) {
    return new State(nextVersion++, label, clock.instant(), title, content, cursor);
}
public void restore(Memento memento) {
    if (!(memento instanceof State state)) {
        throw new IllegalArgumentException("Foreign memento: " + memento);
    }
    title = state.title(); content = state.content(); cursor = state.cursor();
}
```

`State` là record gồm `String` và int bất biến nên snapshot không thể bị sửa sau đó. Memento từ nơi khác (test dùng một `Memento` ẩn danh) bị từ chối vì là "foreign".

`History` là dòng thời gian tuyến tính có giới hạn với chỉ số `current`. `commit` loại bỏ nhánh redo và xóa phiên bản cũ nhất khi vượt `capacity`:

```java
versions.subList(current + 1, versions.size()).clear();
versions.add(memento);
if (versions.size() > capacity) versions.remove(0);
current = versions.size() - 1;
```

`undo()` và `redo()` chỉ dịch chỉ số và trả memento đích dưới dạng `Optional` (rỗng ở hai đầu). `EditorSession` nối hai phần: constructor commit snapshot `"initial"` để trạng thái đầu tiên luôn quay về được, còn `undo`/`redo` gọi `editor.restore(...)`.

## 5. Ví dụ sử dụng

Từ `MementoMain`:

```java
EditorSession session = new EditorSession(new Editor(), new History(5));
Editor editor = session.editor();
editor.setTitle("Release notes");
editor.insert("Version 1");
session.commit("first draft");
editor.insert(" - added search");
session.commit("added search");
editor.insert(" - WIP");        // chưa commit
session.undo();                  // về "Version 1 - added search"
session.undo();                  // về "Version 1"
session.redo();                  // tiến lại
```

Lưu ý phần sửa " - WIP" chưa commit không nằm trong memento nào và mất ở lần undo đầu tiên; hãy commit trước khi muốn quay lại được.

## 6. Đánh đổi, cạm bẫy

- Bộ nhớ: mỗi snapshot sao chép toàn bộ trạng thái. `capacity` của `History` giới hạn điều này; với tài liệu lớn nên dùng delta (undo dựa trên Command).
- Java không có `friend`, nên đóng gói dựa vào kiểu lồng private cộng kiểm tra `instanceof`, chứ compiler không ngăn mọi cách dùng sai.
- Commit sau khi undo sẽ xóa nhánh redo (có test `branchDiscard`). Đây là hành vi chuẩn của lịch sử tuyến tính nhưng có thể gây bất ngờ.
- `History` và `Editor` không thread-safe.
- KHÔNG dùng khi trạng thái rất lớn mà thay đổi nhỏ, hoặc đối tượng có thể dựng lại rẻ từ dữ liệu khác.
- Liên quan: Command (đảo ngược thao tác thay vì lưu trạng thái; thường dùng chung), Iterator (cursor có thể lưu vị trí), Prototype.

## 7. Mã nguồn và test

- Mã nguồn: [`memento/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/)
- Demo: [`MementoMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/MementoMain.java)
- Test: [`MementoTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/memento/MementoTest.java)

```bash
./gradlew test --tests MementoTest
```
