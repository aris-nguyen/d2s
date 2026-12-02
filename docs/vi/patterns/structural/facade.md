# Facade

## 1. Bài toán thực tế

Đặt một đơn hàng động tới ba hệ thống con: kho (giữ hàng), thanh toán (trừ tiền khách) và vận chuyển (lên lịch giao). Mỗi bước đều có thể lỗi, và khi bước sau lỗi thì các bước trước phải được hoàn tác (hoàn tiền, trả hàng về kho). Nếu mỗi controller hay job tự cài lại chuỗi này, logic bù trừ sẽ bị copy, bị quên hoặc sai thứ tự.

## 2. Ý định (Intent)

Cung cấp một interface thống nhất, đơn giản hơn cho một tập interface trong hệ thống con, để hệ thống con dễ dùng hơn.

## 3. Cấu trúc

```mermaid
classDiagram
    class CheckoutFacade {
        <<Facade>>
        +checkout(OrderRequest) CheckoutResult
        -rollback(List~Compensation~) List~String~
    }
    class InventoryService {
        <<interface>>
        +reserve(sku, qty)
        +release(sku, qty)
    }
    class PaymentService {
        <<interface>>
        +charge(customerId, amount) String
        +refund(paymentId)
    }
    class ShippingService {
        <<interface>>
        +schedule(orderId, address) String
        +cancel(trackingId)
    }
    class CheckoutResult {
        <<sealed interface>>
    }
    class Confirmed {
        <<record>>
        orderId, paymentId, trackingId
    }
    class Failed {
        <<record>>
        orderId, failedStep, reason, compensationErrors
    }
    class OrderRequest {
        <<record>>
    }
    CheckoutFacade --> InventoryService
    CheckoutFacade --> PaymentService
    CheckoutFacade --> ShippingService
    CheckoutFacade ..> OrderRequest
    CheckoutFacade ..> CheckoutResult
    CheckoutResult <|.. Confirmed
    CheckoutResult <|.. Failed
```

## 4. Phân tích cài đặt

Facade chỉ phơi ra một phương thức `checkout`, giấu việc sắp xếp trình tự, chuyển đổi lỗi và bù trừ. Nó ghi lại một hành động hoàn tác sau mỗi bước thành công:

```java
for (OrderRequest.Line line : order.lines()) {
    inventory.reserve(line.sku(), line.quantity());
    undo.add(new Compensation("release " + line.sku(), () -> inventory.release(line.sku(), line.quantity())));
}
step = CheckoutResult.Step.PAYMENT;
String paymentId = payment.charge(order.customerId(), order.total());
undo.add(new Compensation("refund " + paymentId, () -> payment.refund(paymentId)));
step = CheckoutResult.Step.SHIPPING;
String trackingId = shipping.schedule(order.orderId(), order.address());
return new CheckoutResult.Confirmed(order.orderId(), paymentId, trackingId);
```

`SubsystemException` ở bất kỳ đâu sẽ thành `Failed(orderId, step, reason, rollback(undo))`. `rollback` chạy các bù trừ theo thứ tự ngược và gom (thay vì ném) lỗi của những bù trừ cũng thất bại, nên một lần hoàn tiền lỗi không chặn việc trả hàng về kho. Kết quả là sealed interface, nên nơi gọi xử lý `Confirmed` và `Failed` đầy đủ thay vì bắt exception. `OrderRequest` tự kiểm tra đầu vào và sao chép các dòng hàng bằng `List.copyOf`.

Các hệ thống con vẫn truy cập trực tiếp được; facade là sự tiện lợi, không phải bức tường.

## 5. Ví dụ sử dụng (`FacadeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant F as CheckoutFacade
    participant I as InventoryService
    participant P as PaymentService
    participant S as ShippingService
    C->>F: checkout(O-2, địa chỉ "Moon base")
    F->>I: reserve(BOOK, 2)
    F->>P: charge(bob, 40)
    P-->>F: PAY-bob
    F->>S: schedule(O-2, "Moon base")
    S-->>F: SubsystemException
    F->>P: refund(PAY-bob)
    F->>I: release(BOOK, 2)
    F-->>C: Failed(step=SHIPPING, ...)
```

Trong demo, đơn `O-1` trả về `Confirmed`; đơn `O-2` lỗi ở bước `SHIPPING`, được hoàn tác, và tồn kho cuối cùng quay về 3.

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Nơi gọi chỉ phụ thuộc một phương thức và một kiểu kết quả; thay đổi hệ thống con được giữ cục bộ.
- Nguy cơ thành god class: hãy giữ facade mỏng, chỉ điều phối, không nhét quy tắc nghiệp vụ.
- Đây là rollback kiểu saga, nỗ lực tối đa, không phải transaction: nếu bù trừ lỗi, trạng thái có thể không nhất quán, vì vậy lỗi được báo trong `compensationErrors` thay vì nuốt đi.
- Cài đặt hiện tại chưa an toàn trong môi trường phân tán (không có idempotency key hay lưu bền log hoàn tác).
- Không dùng facade khi hệ thống con vốn chỉ là một lời gọi đơn giản, hoặc khi client thực sự cần kiểm soát chi tiết.

**Pattern liên quan:** Adapter (chuyển một interface chứ không đơn giản hóa nhiều interface); Mediator (điều phối các đồng nghiệp biết nhau); Singleton (facade thường là singleton); Abstract Factory (có thể giấu cách tạo các hệ thống con).

## 7. Mã nguồn, test, cách chạy

- [`CheckoutFacade`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/CheckoutFacade.java)
- [`CheckoutResult`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/CheckoutResult.java), [`OrderRequest`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/OrderRequest.java)
- [`InventoryService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/InventoryService.java), [`PaymentService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/PaymentService.java), [`ShippingService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/ShippingService.java)
- [`FacadeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/facade/FacadeMain.java)
- [`CheckoutFacadeTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/facade/CheckoutFacadeTest.java)

```bash
./gradlew test --tests CheckoutFacadeTest
```
