# State

## 1. Bài toán thực tế

Đơn hàng đi qua `CREATED`, `PAID`, `SHIPPED`, `DELIVERED` hoặc `CANCELLED`. Việc được phép làm phụ thuộc vào trạng thái hiện tại: không thể giao đơn chưa thanh toán hay hủy đơn đã giao. Nếu mã hóa bằng `if (status == ...)` rải rác trong mọi phương thức thì luật bị phân tán và các chuyển trạng thái sai dễ bị bỏ sót.

## 2. Ý định (Intent)

Cho phép đối tượng thay đổi hành vi khi trạng thái nội bộ thay đổi, bằng cách ủy quyền hành vi theo trạng thái cho các đối tượng state.

## 3. Cấu trúc

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PAID : pay
    CREATED --> CANCELLED : cancel
    PAID --> SHIPPED : ship
    PAID --> CANCELLED : cancel
    SHIPPED --> DELIVERED : deliver
    DELIVERED --> [*]
    CANCELLED --> [*]
```

```mermaid
classDiagram
    class Order {
        -state OrderState
        -history List~Transition~
        +pay()
        +ship()
        +deliver()
        +cancel()
        +state() OrderState
    }
    class OrderState {
        <<enum>>
        CREATED
        PAID
        SHIPPED
        DELIVERED
        CANCELLED
        ~pay() OrderState
        ~ship() OrderState
        ~deliver() OrderState
        ~cancel() OrderState
        +apply(Action) OrderState
        +isTerminal() boolean
    }
    class Action {
        <<enum>>
        PAY SHIP DELIVER CANCEL
    }
    class Transition {
        <<record>>
        from, to, action
    }
    class IllegalOrderTransitionException
    Order --> OrderState : state
    Order +-- Transition
    OrderState +-- Action
    OrderState ..> IllegalOrderTransitionException : throws
```

| Vai trò GoF | Class |
|---|---|
| Context | `Order` |
| State | `OrderState` (kiểu enum) |
| ConcreteState | các hằng enum có thân: `CREATED`, `PAID`, `SHIPPED` (`DELIVERED` và `CANCELLED` không có) |

## 4. Phân tích cài đặt

`OrderState` là enum mà mỗi hằng chỉ override những chuyển trạng thái nó cho phép. Các phương thức gốc mặc định từ chối tất cả:

```java
OrderState pay()     { throw reject(Action.PAY); }
OrderState ship()    { throw reject(Action.SHIP); }
// deliver(), cancel() tương tự

CREATED { OrderState pay() { return PAID; }  OrderState cancel() { return CANCELLED; } },
PAID    { OrderState ship() { return SHIPPED; } OrderState cancel() { return CANCELLED; } },
SHIPPED { OrderState deliver() { return DELIVERED; } },
DELIVERED, CANCELLED;   // trạng thái cuối: chỉ kế thừa phần từ chối
```

Kiểu "từ chối mặc định" này giúp thêm state mới vẫn an toàn cho đến khi bạn chủ động cho phép điều gì đó. Mỗi phương thức trả về state kế tiếp thay vì sửa context, nên state là singleton không trạng thái. `apply(Action)` điều phối bằng `switch` expression đầy đủ, nên thêm `Action` mà quên xử lý sẽ lỗi biên dịch.

`Order` rất mỏng. Mỗi phương thức public gọi `apply`, nó tính state kế tiếp trước rồi mới ghi `Transition` và đổi `state`:

```java
private void apply(OrderState.Action action) {
    OrderState next = state.apply(action);   // ném lỗi trước khi thay đổi bất cứ thứ gì
    history.add(new Transition(state, next, action));
    state = next;
}
```

Nếu chuyển trạng thái không hợp lệ, `IllegalOrderTransitionException` (mang `from()` và `action()`) được ném và cả state lẫn history đều không đổi. `history()` trả về bản sao bất biến.

## 5. Ví dụ sử dụng

Từ `StateMain`:

```java
Order order = new Order("ORD-2026-X");
order.pay();      // PAID
order.ship();     // SHIPPED
order.deliver();  // DELIVERED
try {
    order.cancel();
} catch (IllegalOrderTransitionException ex) {
    System.out.println("Blocked illegal transition: " + ex.getMessage());
}
// thông báo: "Cannot cancel an order that is DELIVERED"
```

## 6. Đánh đổi, cạm bẫy

- State dạng enum gọn khi state không mang dữ liệu riêng. Nếu state cần trường theo từng instance hoặc hành vi nặng, hãy dùng class riêng (hoặc sealed record).
- Mọi chuyển trạng thái nằm trong một file, dễ review nhưng lớn dần theo số state và action (ma trận state x action).
- `Order` có thể thay đổi và không thread-safe; cần bảo vệ từ bên ngoài nếu dùng chung.
- KHÔNG dùng với hai ba trạng thái và luật tầm thường; một boolean hay phép kiểm tra đơn giản rõ ràng hơn.
- Liên quan: Strategy (cùng hình dạng ủy quyền, nhưng client chọn strategy còn state tự chuyển), Observer (phát sự kiện mỗi `Transition`), Memento (danh sách history chỉ là nhật ký nhẹ, không phải snapshot khôi phục được).

## 7. Mã nguồn và test

- Mã nguồn: [`state/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/state/)
- Demo: [`StateMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/state/StateMain.java)
- Test: [`StateTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/state/StateTest.java)

```bash
./gradlew test --tests StateTest
```
