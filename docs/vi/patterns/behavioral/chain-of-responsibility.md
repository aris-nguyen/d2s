# Chain of Responsibility

## 1. Bài toán thực tế

Trước khi nhận một đơn hàng, backend thương mại điện tử phải xác thực người gọi, kiểm tra vai trò, giới hạn tần suất, đảm bảo giỏ hàng không rỗng và kiểm tra tồn kho. Nếu nhét tất cả vào một chuỗi `if`, phương thức checkout sẽ dài, khó đổi thứ tự và không tái sử dụng được (ví dụ luồng "đặt lại" muốn bỏ qua rate limit).

## 2. Ý định (Intent)

Chuyển một yêu cầu dọc theo chuỗi các handler, mỗi handler tự quyết định từ chối hoặc giao cho handler kế tiếp, để bên gửi không cần biết handler nào xử lý.

## 3. Cấu trúc

```mermaid
classDiagram
    class OrderValidationHandler {
        <<interface>>
        +handle(OrderRequest, ValidationChain) ValidationResult
    }
    class ValidationChain {
        <<interface>>
        +proceed(OrderRequest) ValidationResult
    }
    class AuthenticationHandler
    class RoleAuthorizationHandler
    class RateLimitHandler
    class CartValidationHandler
    class InventoryCheckHandler
    class OrderValidationPipeline {
        +validate(OrderRequest) ValidationResult
        +validateOrThrow(OrderRequest)
    }
    class ValidationResult {
        <<sealed interface>>
    }
    OrderValidationHandler <|.. AuthenticationHandler
    OrderValidationHandler <|.. RoleAuthorizationHandler
    OrderValidationHandler <|.. RateLimitHandler
    OrderValidationHandler <|.. CartValidationHandler
    OrderValidationHandler <|.. InventoryCheckHandler
    OrderValidationPipeline o-- OrderValidationHandler
    OrderValidationHandler ..> ValidationChain : next
    OrderValidationHandler ..> ValidationResult
```

Ánh xạ vai trò GoF:

| Vai trò GoF | Class |
|---|---|
| Handler | `OrderValidationHandler` (functional interface) |
| ConcreteHandler | `AuthenticationHandler`, `RoleAuthorizationHandler`, `RateLimitHandler`, `CartValidationHandler`, `InventoryCheckHandler` |
| Client / nơi lắp chuỗi | `OrderValidationPipeline` và `Builder` của nó |
| Request | `OrderRequest` (record) |

```mermaid
sequenceDiagram
    participant C as Client
    participant P as OrderValidationPipeline
    participant A as AuthenticationHandler
    participant R as RoleAuthorizationHandler
    C->>P: validate(request)
    P->>A: handle(request, next)
    alt thiếu token
        A-->>C: Rejected(AUTH_FAILED)
    else token hợp lệ
        A->>R: next.proceed(request)
        R-->>C: Passed hoặc Rejected(FORBIDDEN)
    end
```

## 4. Phân tích cài đặt

Handler không giữ trường `next`. Phần "còn lại của chuỗi" được truyền vào qua tham số `ValidationChain`, nên handler không có trạng thái và dùng chung được:

```java
@FunctionalInterface
public interface OrderValidationHandler {
    ValidationResult handle(OrderRequest request, ValidationChain next);
}
```

Một handler cụ thể hoặc dừng sớm bằng kết quả `Rejected`, hoặc gọi `next.proceed(request)`:

```java
if (request.lines().isEmpty()) {
    return ValidationResult.rejected(CODE, "Cart validation failed: Order cart cannot be empty");
}
return next.proceed(request);
```

`OrderValidationPipeline.link(index)` dựng chuỗi theo kiểu lazy từ một danh sách bất biến. Mắt xích cuối trả về `ValidationResult.passed()`:

```java
private ValidationChain link(int index) {
    if (index == handlers.size()) {
        return request -> ValidationResult.passed();
    }
    OrderValidationHandler handler = handlers.get(index);
    return request -> handler.handle(request, link(index + 1));
}
```

Kết quả là `sealed interface ValidationResult` gồm `Passed` và `Rejected(code, message)`, nên bên gọi dùng pattern matching thay vì bắt exception. `validateOrThrow` chuyển một lần từ chối thành `ValidationException` mang theo `code`.

## 5. Ví dụ sử dụng

Từ `ChainOfResponsibilityMain`:

```java
OrderValidationPipeline pipeline = OrderValidationPipeline.builder()
        .add(new AuthenticationHandler())
        .add(new RoleAuthorizationHandler(Set.of(OrderRequest.Role.CUSTOMER)))
        .add(new RateLimitHandler(60))
        .add(new CartValidationHandler())
        .add(new InventoryCheckHandler(sku -> stock.getOrDefault(sku, 0)))
        .build();

pipeline.validate(new OrderRequest("ORD-1002", null, Role.CUSTOMER, 10, lines));
// Rejected[code=AUTH_FAILED, ...]
```

Đơn `ORD-1003` đặt 20 cây bút trong khi kho chỉ còn 5, bị `InventoryCheckHandler` từ chối với mã `OUT_OF_STOCK`.

## 6. Đánh đổi, cạm bẫy

- Thứ tự quan trọng: đặt kiểm tra rẻ (xác thực, rate limit) trước kiểm tra đắt (tra tồn kho). Builder không ép thứ tự này.
- Handler trả kết quả mà không gọi `next.proceed` sẽ bỏ qua mọi kiểm tra phía sau. Đó là hành vi mong muốn khi từ chối, nhưng là lỗi nếu xảy ra ở nhánh thành công. Mắt xích cuối trả `passed()`, nên đi tới cuối nghĩa là mọi handler đều đồng ý.
- Chuỗi dài khó debug hơn một phương thức; hãy gán `code` ổn định cho mỗi lần từ chối (`AUTH_FAILED`, `FORBIDDEN`, `RATE_LIMITED`, `EMPTY_CART`, `OUT_OF_STOCK`).
- KHÔNG dùng khi mọi bước đều phải chạy và gộp kết quả (hãy dùng danh sách validator và thu thập mọi lỗi), hoặc khi chỉ có hai bước cố định.
- Liên quan: Decorator (cùng hình dạng bọc nhưng mọi lớp đều chạy), Command (request có thể là command), Strategy (chọn một thuật toán thay vì chuyển tiếp).

## 7. Mã nguồn và test

- Mã nguồn: [`chain/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/)
- Demo: [`ChainOfResponsibilityMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/ChainOfResponsibilityMain.java)
- Test: [`ChainOfResponsibilityTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/chain/ChainOfResponsibilityTest.java)

```bash
./gradlew test --tests ChainOfResponsibilityTest
```
