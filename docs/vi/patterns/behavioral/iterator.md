# Iterator

## 1. Bài toán thực tế

API lịch sử đơn hàng từ xa trả kết quả theo trang kèm token "trang kế tiếp". Bên gọi chỉ muốn duyệt qua mọi đơn hàng, không muốn tự quản lý token, không tải trước toàn bộ trang và không cần biết phải gọi từ xa bao nhiêu lần.

## 2. Ý định (Intent)

Cung cấp cách truy cập tuần tự các phần tử của một tập hợp mà không làm lộ cách biểu diễn bên trong.

## 3. Cấu trúc

```mermaid
classDiagram
    class Iterable~T~ {
        <<interface>>
        +iterator() Iterator
    }
    class Iterator~T~ {
        <<interface>>
        +hasNext() boolean
        +next() T
    }
    class PagedIterable~T~ {
        +iterator() Iterator
        +stream() Stream
    }
    class PageCursor~T~ {
        -current Iterator
        -nextToken String
        +hasNext() boolean
        +next() T
    }
    class PageFetcher~T~ {
        <<functional interface>>
        +fetch(String) Page
    }
    class Page~T~ {
        <<record>>
        items, nextToken
    }
    class OrderHistoryApi {
        +fetchPage(String) Page
        +history() PagedIterable
    }
    Iterable <|.. PagedIterable
    Iterator <|.. PageCursor
    PagedIterable ..> PageCursor : creates
    PagedIterable o-- PageFetcher
    PageFetcher ..> Page
    OrderHistoryApi ..> PagedIterable
```

| Vai trò GoF | Class |
|---|---|
| Aggregate | `PagedIterable<T>` (implements `Iterable<T>`) |
| Iterator | `PageCursor<T>` (nested private, implements `Iterator<T>`) |
| Nguồn dữ liệu | `PageFetcher<T>`, cụ thể là `OrderHistoryApi::fetchPage` |
| Phần tử / trang | `OrderSummary`, `Page<T>` |

## 4. Phân tích cài đặt

`PagedIterable` chỉ là một factory mỏng. Mỗi lần gọi `iterator()` trả về một `PageCursor` mới, nên cùng một iterable duyệt được nhiều lần (test duyệt hai lần):

```java
public Iterator<T> iterator() { return new PageCursor<>(fetcher); }
```

Cursor chạy lazy. Không có gì được tải cho đến khi `hasNext()` được gọi, và nó bỏ qua các trang rỗng:

```java
public boolean hasNext() {
    while (!current.hasNext() && !exhausted) {
        loadNextPage();
    }
    return current.hasNext();
}
```

`loadNextPage()` tải bằng token đã lưu, đổi `current` sang iterator của trang mới và đặt `exhausted` khi `nextToken` là `null`. Nó cũng phòng server lỗi: nếu token trả về trùng với token vừa gửi, nó ném `IllegalStateException("Pagination cursor did not advance")` thay vì lặp vô hạn. `Page` sao chép danh sách phòng thủ, và iterator không hỗ trợ `remove()`.

`OrderHistoryApi` giả lập dịch vụ từ xa bằng token `offset:N` và đếm `calls()`, test dùng để chứng minh tính lazy.

## 5. Ví dụ sử dụng

Từ `IteratorMain` (7 đơn, kích thước trang 3):

```java
OrderHistoryApi api = new OrderHistoryApi(orders, 3);
for (OrderSummary order : api.history()) {
    System.out.println(order.id() + " total=" + order.total()
            + " (remote calls so far: " + api.calls() + ")");
}
```

Bộ đếm đi qua 1, 1, 1, 2, 2, 2, 3: trang chỉ được tải khi trang trước đã dùng hết. `api.history().stream().findFirst()` chỉ gọi từ xa đúng một lần.

## 6. Đánh đổi, cạm bẫy

- Cursor có trạng thái và không thread-safe; mỗi thread nên dùng iterator riêng.
- Trang được tải theo nhu cầu, nên lỗi mạng có thể xuất hiện giữa vòng `for` dưới dạng unchecked exception.
- Kết quả phản ánh dữ liệu lúc tải; nếu dữ liệu từ xa đổi giữa các trang có thể bị trùng hoặc sót (hạn chế của offset token; keyset token an toàn hơn).
- KHÔNG tự viết iterator khi `List`, `Stream.iterate` hay `Stream.generate` đã đủ; iterator tự viết dành cho trường hợp như này, khi cần che giấu một nguồn ngoài lazy.
- Liên quan: Composite (duyệt cây), Factory Method (`iterator()` là một factory method), Memento (cursor có thể lưu vị trí), Visitor.

## 7. Mã nguồn và test

- Mã nguồn: [`iterator/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/)
- Demo: [`IteratorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/IteratorMain.java)
- Test: [`IteratorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/iterator/IteratorTest.java)

```bash
./gradlew test --tests IteratorTest
```
