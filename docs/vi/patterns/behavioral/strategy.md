# Strategy

## 1. Bài toán thực tế

Checkout hỗ trợ nhiều phương thức thanh toán (thẻ tín dụng, PayPal) và nhiều chính sách vận chuyển (standard miễn phí khi vượt ngưỡng, express). Một `switch` theo tên phương thức trong code checkout sẽ phình ra theo từng lựa chọn mới và trộn lẫn luật kiểm tra của các nhà cung cấp không liên quan.

## 2. Ý định (Intent)

Định nghĩa một họ thuật toán có thể thay thế cho nhau, đóng gói từng thuật toán, và để client chọn cái nào dùng lúc chạy.

## 3. Cấu trúc

```mermaid
classDiagram
    class CheckoutService {
        +checkout(Request) Result
    }
    class StrategyRegistry~S~ {
        +require(String) S
        +keys() Set
    }
    class PaymentStrategy {
        <<interface>>
        +key() String
        +pay(BigDecimal, String) PaymentReceipt
    }
    class CreditCardPayment
    class PayPalPayment
    class ShippingFeeStrategy {
        <<functional interface>>
        +fee(Parcel) BigDecimal
        +weightBased(base, perKg)$ ShippingFeeStrategy
        +freeOver(threshold, otherwise)$ ShippingFeeStrategy
    }
    class UnknownStrategyException
    PaymentStrategy <|.. CreditCardPayment
    PaymentStrategy <|.. PayPalPayment
    CheckoutService o-- StrategyRegistry : payments
    CheckoutService o-- StrategyRegistry : shipping
    StrategyRegistry o-- PaymentStrategy
    StrategyRegistry o-- ShippingFeeStrategy
    StrategyRegistry ..> UnknownStrategyException
```

| Vai trò GoF | Class |
|---|---|
| Strategy | `PaymentStrategy`, `ShippingFeeStrategy` |
| ConcreteStrategy | `CreditCardPayment`, `PayPalPayment`, và các lambda từ `weightBased` / `freeOver` |
| Context | `CheckoutService` |
| Tra cứu strategy | `StrategyRegistry<S>` |

## 4. Phân tích cài đặt

Hai kiểu strategy được trình bày cạnh nhau. `PaymentStrategy` là interface cổ điển với các cài đặt có tên, tự kiểm tra định dạng tài khoản:

```java
// CreditCardPayment
String digits = account.replaceAll("[\\s-]", "");
if (!digits.matches("\\d{12,19}")) throw new IllegalArgumentException("card number must contain 12-19 digits");
return new PaymentReceipt(KEY, amount, "Paid " + amount + " using Credit Card ****" + last4);
```

Biên lai chỉ chứa bốn số cuối. `ShippingFeeStrategy` là `@FunctionalInterface` với các static factory trả về lambda ghép được; `freeOver` bọc một strategy khác:

```java
static ShippingFeeStrategy freeOver(BigDecimal threshold, ShippingFeeStrategy otherwise) {
    return parcel -> parcel.subtotal().compareTo(threshold) >= 0 ? BigDecimal.ZERO : otherwise.fee(parcel);
}
```

`StrategyRegistry<S>` thay cho `switch`. Nó được dựng bằng `Builder` (khóa trùng sẽ fail ngay), lưu dưới dạng map đã sắp xếp không sửa được, và `require(key)` ném `UnknownStrategyException` với thông báo liệt kê các khóa hiện có.

`CheckoutService.checkout` là context. Nó tra cả hai strategy theo khóa, tính phí (làm tròn 2 chữ số, `HALF_UP`), cộng vào subtotal rồi gọi `payment.pay(total, account)`. Thêm phương thức thanh toán chỉ cần thêm một class và một lần `register`; `CheckoutService` không đổi.

## 5. Ví dụ sử dụng

Từ `StrategyMain`:

```java
CheckoutService service = new CheckoutService(paymentRegistry(), shippingRegistry());

service.checkout(new CheckoutService.Request(
        new BigDecimal("250.00"), new BigDecimal("2"),
        "credit-card", "1234-5678-9012-3456", "standard"));   // phí ship 0.00 (miễn phí trên 100)

service.checkout(new CheckoutService.Request(
        new BigDecimal("40.00"), new BigDecimal("2"),
        "paypal", "user@example.com", "express"));            // phí ship 12.00, tổng 52.00
```

## 6. Đánh đổi, cạm bẫy

- Client phải biết các khóa (`"credit-card"`, `"express"`). Gõ sai chỉ bị phát hiện lúc chạy bởi `UnknownStrategyException`; có thể dùng enum cho khóa để chặt kiểu hơn.
- Nhiều class hơn `switch`. Với hai nhánh tầm thường không bao giờ đổi, `switch` là đủ.
- Các strategy ở đây không có trạng thái và dùng chung; strategy có trạng thái không được đặt vào registry dùng chung.
- `PaymentStrategy.pay` trả biên lai ngay trong tiến trình; gọi cổng thanh toán thật cần timeout, idempotency và ánh xạ lỗi.
- KHÔNG dùng khi thuật toán không bao giờ thay đổi hoặc chỉ có một biến thể.
- Liên quan: State (đối tượng tự đổi strategy theo thời gian), Template Method (thay đổi bước bằng kế thừa thay vì kết hợp), Factory/Registry (việc chọn), Decorator (`freeOver` bọc giống decorator).

## 7. Mã nguồn và test

- Mã nguồn: [`strategy/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/)
- Demo: [`StrategyMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/StrategyMain.java)
- Test: [`StrategyTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/StrategyTest.java)

```bash
./gradlew test --tests StrategyTest
```
