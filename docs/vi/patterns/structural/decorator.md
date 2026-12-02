# Decorator

## 1. Bài toán thực tế

Mỗi lời gọi tới API đối tác cần header `Authorization`, cơ chế retry với exponential backoff cho các phản hồi 5xx chập chờn, và một dòng log. Nhét tất cả vào một lớp con của `HttpClient` sẽ thành "god class"; kế thừa cho từng tổ hợp (`RetryingLoggingClient`, `AuthLoggingClient`, ...) thì bùng nổ số lớp. Mỗi service lại cần một tập con khác nhau, theo thứ tự khác nhau.

## 2. Ý định (Intent)

Gắn thêm trách nhiệm cho một đối tượng một cách động, như một lựa chọn linh hoạt thay cho kế thừa.

## 3. Cấu trúc

```mermaid
classDiagram
    class ApiClient {
        <<functional interface, Component>>
        +send(ApiRequest) ApiResponse
    }
    class ApiClientDecorator {
        <<abstract, Decorator>>
        -ApiClient delegate
        #delegate() ApiClient
    }
    class AuthHeaderClient {
        -Supplier~String~ tokenSupplier
    }
    class RetryingClient {
        -int maxAttempts
        -Duration initialBackoff
        -Consumer~Duration~ sleeper
    }
    class LoggingClient {
        -Consumer~String~ log
    }
    ApiClient <|.. ApiClientDecorator
    ApiClientDecorator <|-- AuthHeaderClient
    ApiClientDecorator <|-- RetryingClient
    ApiClientDecorator <|-- LoggingClient
    ApiClientDecorator o--> ApiClient : bọc
```

ConcreteComponent trong demo là một lambda (`flakyTransport`); `ApiClient` là `@FunctionalInterface` nên lambda nào cũng làm nền được.

## 4. Phân tích cài đặt

`ApiClientDecorator` lưu client được bọc và đưa ra qua `delegate()`. Mỗi decorator cụ thể thay đổi hành vi quanh lời gọi đó.

`AuthHeaderClient` lấy token tại thời điểm gọi (nên xoay vòng token hoạt động), thất bại ngay nếu không có, và chuyển tiếp một bản sao đã bổ sung của request bất biến:

```java
String token = tokenSupplier.get();
if (token == null || token.isBlank()) throw new IllegalStateException("No auth token available");
return delegate().send(request.withHeader("Authorization", "Bearer " + token));
```

`RetryingClient` retry khi gặp phản hồi 5xx và `TransportException`, nhân đôi backoff sau mỗi lần. Hàm sleeper được tiêm vào để test (và demo) không thật sự ngủ:

```java
if (!response.isServerError() || attempt == maxAttempts) return response;
...
sleeper.accept(backoff);
backoff = backoff.multipliedBy(2);
```

Lỗi client (4xx) trả về ngay, không retry. Sau lần cuối, phản hồi 5xx cuối cùng được trả về, hoặc `TransportException` được ném lại. `LoggingClient` ghi `METHOD url -> status` hoặc `failed: message` rồi ném lại lỗi.

## 5. Ví dụ sử dụng (`DecoratorMain`)

```java
ApiClient client = new RetryingClient(
        new LoggingClient(new AuthHeaderClient(flakyTransport, () -> "secret-token"), System.out::println),
        5, Duration.ofMillis(100), d -> { });
client.send(ApiRequest.get("https://api.example.com/orders"));
```

```mermaid
sequenceDiagram
    participant C as Caller
    participant R as RetryingClient
    participant L as LoggingClient
    participant A as AuthHeaderClient
    participant T as transport (lambda)
    C->>R: send(request)
    R->>L: send(request)
    L->>A: send(request)
    A->>T: send(request + Authorization)
    T-->>A: 503
    A-->>L: 503
    L-->>R: log "GET ... -> 503"
    R->>R: sleep(100ms), thử lại
    Note over R,T: lần thứ ba trả về 200
    R-->>C: ApiResponse(200)
```

Vì logging nằm bên trong retry nên mọi lần thử đều được log. Đảo thứ tự thì chỉ log kết quả cuối: thứ tự là một phần của thiết kế (test `Composition.order`).

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Các hành vi ghép được và test riêng lẻ được; thêm hành vi mới không phải sửa lớp có sẵn.
- Nhiều đối tượng bọc nhỏ, stack trace sâu hơn.
- Thứ tự quan trọng (retry bên ngoài auth thì mỗi lần thử lấy lại token, thường là điều mong muốn; ngược lại thì chưa chắc).
- Retry request không idempotent rất nguy hiểm; demo này chỉ mô hình hóa retry khi lỗi server và lỗi truyền tải, nên hãy áp dụng có chủ đích cho các lời gọi idempotent.
- Decorator không nên phụ thuộc vào kiểu cụ thể của đối tượng được bọc. Không cần dùng khi chỉ có một hành vi cố định: cứ đặt thẳng vào lớp.

**Pattern liên quan:** Proxy (cùng hình dạng nhưng kiểm soát truy cập thay vì thêm tính năng; xem chuỗi video service), Composite (đệ quy, nhiều con), Adapter (đổi interface), Chain of Responsibility.

## 7. Mã nguồn, test, cách chạy

- [`ApiClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/ApiClient.java), [`ApiClientDecorator`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/ApiClientDecorator.java)
- [`AuthHeaderClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/AuthHeaderClient.java), [`RetryingClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/RetryingClient.java), [`LoggingClient`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/LoggingClient.java)
- [`DecoratorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/decorator/DecoratorMain.java)
- [`ApiClientDecoratorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/decorator/ApiClientDecoratorTest.java)

```bash
./gradlew test --tests ApiClientDecoratorTest
```
