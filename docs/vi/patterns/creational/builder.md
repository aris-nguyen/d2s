# Builder

## 1. Bài toán thực tế

Một lời gọi HTTP có hai phần bắt buộc (method, URI) và rất nhiều phần tùy chọn (header, query parameter, body, timeout). Constructor kiểu telescoping như `new Request(GET, uri, null, null, null, 5s)` rất khó đọc, còn một bean có setter thì có thể bị gửi đi khi mới cấu hình dở. Một số quy tắc liên quan nhiều trường: `GET` không được có body, và có body thì phải có `Content-Type`.

## 2. Ý định (Intent)

Tách việc xây dựng từng bước một đối tượng phức tạp khỏi cách biểu diễn của nó, để cùng một quy trình tạo ra kết quả đã được kiểm tra và bất biến.

## 3. Cấu trúc

```mermaid
classDiagram
    class ApiRequest {
        -HttpMethod method
        -URI uri
        -Map headers
        -Map queryParams
        -String body
        -Duration timeout
        -ApiRequest(Builder)
        +builder(method, uri) Builder$
        +toBuilder() Builder
        +fullUrl() String
    }
    class Builder {
        <<ApiRequest.Builder>>
        +header(name, value) Builder
        +queryParam(name, value) Builder
        +body(body) Builder
        +timeout(Duration) Builder
        +build() ApiRequest
    }
    class ApiRequests {
        <<Director>>
        +getJson(uri) Builder$
        +postJson(uri, json, token) Builder$
    }
    class HttpMethod {
        <<enumeration>>
        GET DELETE POST PUT PATCH
        +bodyAllowed() boolean
    }
    class InvalidRequestException
    ApiRequest +-- Builder
    Builder ..> ApiRequest : tạo
    Builder ..> InvalidRequestException : ném
    ApiRequests ..> Builder : điều khiển
    ApiRequest --> HttpMethod
```

Vai trò: `ApiRequest` là product, `ApiRequest.Builder` là builder, `ApiRequests` là director tùy chọn chứa các công thức dựng sẵn.

## 4. Phân tích cài đặt

Constructor của product là private và nhận builder, sao chép trạng thái vào các collection không thể sửa (header không phân biệt hoa thường nhờ `TreeMap(String.CASE_INSENSITIVE_ORDER)`):

```java
private ApiRequest(Builder b) {
    ...
    this.headers = Collections.unmodifiableMap(copy);
    this.queryParams = Collections.unmodifiableMap(new LinkedHashMap<>(b.queryParams));
}
```

Các setter kiểm tra từng giá trị rồi trả về `this` để nối chuỗi. Mọi ràng buộc liên trường được kiểm tra đúng một lần trong `build()`:

```java
if (body != null && !method.bodyAllowed()) {
    throw new InvalidRequestException(method + " requests must not have a body");
}
if (body != null && !headers.containsKey("Content-Type")) {
    throw new InvalidRequestException("A body requires a Content-Type header");
}
```

`build()` còn kiểm tra scheme là `http`/`https`, có host, timeout dương (mặc định 30 giây). `toBuilder()` trả về builder đã điền sẵn để tạo bản sửa đổi mà không động vào bản gốc. Director `ApiRequests.postJson` đặt `Accept`, `Content-Type`, `Authorization: Bearer ...` và body, rồi trả builder để nơi gọi vẫn tùy biến tiếp được.

## 5. Ví dụ sử dụng (`BuilderMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant B as ApiRequest.Builder
    participant R as ApiRequest
    C->>B: ApiRequest.builder(GET, uri)
    C->>B: queryParam("status","OPEN")
    C->>B: timeout(5s)
    C->>B: build()
    B->>B: kiểm tra các ràng buộc
    B->>R: new ApiRequest(this)
    R-->>C: request bất biến
```

```java
ApiRequest search = ApiRequest.builder(HttpMethod.GET, "https://api.example.com/v1/orders")
        .queryParam("status", "OPEN").queryParam("limit", "50")
        .timeout(Duration.ofSeconds(5)).build();
// GET https://api.example.com/v1/orders?status=OPEN&limit=50

ApiRequest.builder(HttpMethod.GET, "https://api.example.com").body("oops").build();
// ném InvalidRequestException: GET requests must not have a body
```

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Đối tượng không hợp lệ không thể tồn tại: việc kiểm tra gom một chỗ và product là bất biến.
- Tốn thêm code và một đối tượng trung gian có thể thay đổi. Với đối tượng chỉ vài trường, hãy dùng record hoặc constructor.
- Builder không thread-safe, chỉ nên lắp ráp trong một luồng; đừng chia sẻ giữa các luồng. `build()` có thể gọi lại nhiều lần và mỗi product sao chép trạng thái riêng (xem test `builderReuse`).
- Cạm bẫy: chỉ kiểm tra trong setter sẽ bỏ sót quy tắc liên trường; hãy để các quy tắc đó trong `build()`.
- Director chỉ đáng dùng khi công thức được tái sử dụng; nếu không thì cấu hình trực tiếp tại chỗ.

**Pattern liên quan:** Abstract Factory và Prototype cũng tạo đối tượng phức tạp (nhưng trong một lần gọi); đối tượng Composite thường được dựng bằng builder; `toBuilder()` gợi lại ý tưởng sao chép rồi sửa của Prototype.

## 7. Mã nguồn, test, cách chạy

- [`ApiRequest`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/ApiRequest.java)
- [`ApiRequests`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/ApiRequests.java)
- [`HttpMethod`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/HttpMethod.java)
- [`BuilderMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/builder/BuilderMain.java)
- [`ApiRequestBuilderTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/builder/ApiRequestBuilderTest.java)

```bash
./gradlew test --tests ApiRequestBuilderTest
```
