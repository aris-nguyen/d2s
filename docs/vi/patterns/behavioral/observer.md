# Observer

## 1. Bài toán thực tế

Khi một đơn hàng được thanh toán hoặc bị hủy, nhiều việc không liên quan phải xảy ra: gửi email cho khách, giữ hoặc nhả tồn kho, có thể cập nhật analytics. Nếu code đơn hàng gọi trực tiếp từng service thì nó phụ thuộc vào tất cả, và thêm/bớt một phản ứng nghĩa là sửa code đơn hàng. Ngoài ra một service lỗi (ví dụ analytics) không được làm các service khác dừng theo.

## 2. Ý định (Intent)

Định nghĩa quan hệ một-nhiều để khi một đối tượng phát ra sự kiện, mọi bên đăng ký được thông báo tự động.

## 3. Cấu trúc

```mermaid
classDiagram
    class OrderEventBus {
        -observers CopyOnWriteArrayList
        +subscribe(OrderObserver) Subscription
        +unsubscribe(OrderObserver) boolean
        +publish(OrderEvent) int
    }
    class OrderObserver {
        <<functional interface>>
        +onOrderEvent(OrderEvent)
    }
    class EmailNotificationService
    class InventoryManagementService
    class OrderEvent {
        <<record>>
        orderId, status, customerEmail, totalAmount, occurredAt
    }
    class OrderStatus {
        <<enum>>
    }
    class Subscription {
        <<interface>>
        +close()
    }
    OrderObserver <|.. EmailNotificationService
    OrderObserver <|.. InventoryManagementService
    OrderEventBus o-- OrderObserver
    OrderEventBus ..> OrderEvent
    OrderEvent --> OrderStatus
    OrderEventBus ..> Subscription : returns
```

| Vai trò GoF | Class |
|---|---|
| Subject | `OrderEventBus` |
| Observer | `OrderObserver` |
| ConcreteObserver | `EmailNotificationService`, `InventoryManagementService`, lambda |
| Sự kiện / trạng thái | `OrderEvent`, `OrderStatus` |

```mermaid
sequenceDiagram
    participant P as Publisher
    participant B as OrderEventBus
    participant E as EmailNotificationService
    participant I as InventoryManagementService
    P->>B: publish(event PAID)
    B->>E: onOrderEvent(event)
    B->>I: onOrderEvent(event)
    Note over B: RuntimeException của một observer được chuyển cho failureHandler, vòng lặp vẫn tiếp tục
```

## 4. Phân tích cài đặt

Subject là một event bus kiểu push: observer nhận nguyên record `OrderEvent` bất biến thay vì tự truy vấn subject. Các observer nằm trong `CopyOnWriteArrayList`, nên việc duyệt trong khi thread khác (hoặc chính observer) đăng ký/hủy là an toàn; test `selfUnsubscribe` cho thấy observer tự gỡ mình khi đang nhận tin.

`subscribe` trả về `Subscription` (một lambda `AutoCloseable`), nên bên gọi hủy đăng ký được bằng try-with-resources và gọi `close()` hai lần cũng không sao:

```java
public Subscription subscribe(OrderObserver observer) {
    observers.add(observer);
    return () -> observers.remove(observer);
}
```

`publish` cô lập lỗi: mỗi observer chạy trong `try`, `RuntimeException` được chuyển cho `failureHandler` được inject, và vòng lặp tiếp tục. Phương thức trả về số observer chạy thành công:

```java
try { observer.onOrderEvent(event); delivered++; }
catch (RuntimeException e) { failureHandler.accept(observer, e); }
```

Mỗi observer tự quyết định điều gì quan trọng. `InventoryManagementService` dùng `switch` trên `event.status()` và bỏ qua mọi trạng thái trừ `PAID` và `CANCELLED`, còn `EmailNotificationService` phản ứng với mọi trạng thái.

## 5. Ví dụ sử dụng

Từ `ObserverMain`:

```java
OrderEventBus bus = new OrderEventBus(
        (observer, error) -> System.out.println("Observer failed: " + error.getMessage()));
bus.subscribe(email);
bus.subscribe(inventory);
bus.subscribe(event -> { throw new IllegalStateException("analytics down"); });

bus.publish(OrderEvent.now("ORD-2026-001", OrderStatus.PAID,
        "customer@example.com", new BigDecimal("299.99")));
```

Email và inventory vẫn chạy dù observer thứ ba ném lỗi, và lỗi được báo qua handler.

## 6. Đánh đổi, cạm bẫy

- Việc chuyển tin đồng bộ trên thread của bên publish, nên observer chậm làm chậm `publish`. Hãy chuyển sang executor nếu observer làm I/O.
- Thứ tự thông báo là thứ tự đăng ký nhưng không nên dựa vào.
- Chỉ `RuntimeException` được cô lập; `Error` vẫn lan ra ngoài.
- Bus giữ tham chiếu mạnh tới subscriber, nên quên hủy đăng ký sẽ rò rỉ (handle `Subscription` sinh ra vì lý do này).
- Sự kiện không được lưu hay thử lại; đây là bus trong tiến trình, không phải message broker.
- KHÔNG dùng khi chỉ một bên cần kết quả (gọi trực tiếp), hoặc khi cần đảm bảo giao nhận giữa các tiến trình (dùng message queue).
- Liên quan: Mediator (định tuyến hai chiều tập trung), Command (sự kiện như lệnh), State (các giá trị status ở đây chính là thứ `state` mô hình hóa).

## 7. Mã nguồn và test

- Mã nguồn: [`observer/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/)
- Demo: [`ObserverMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/ObserverMain.java)
- Test: [`ObserverTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/observer/ObserverTest.java)

```bash
./gradlew test --tests ObserverTest
```
