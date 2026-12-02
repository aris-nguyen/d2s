# Bridge

## 1. Bài toán thực tế

Một nền tảng vận hành gửi hai loại thông báo (cảnh báo nghiêm trọng, tóm tắt hằng đêm) qua ba kênh (email, SMS, Slack). Nếu kế thừa cho từng tổ hợp sẽ có `AlertEmail`, `AlertSms`, `AlertSlack`, `SummaryEmail`, ... và mỗi kênh hay loại thông báo mới làm số lớp nhân lên. Loại thông báo (nói gì) và kênh (gửi thế nào) thay đổi độc lập với nhau.

## 2. Ý định (Intent)

Tách abstraction khỏi implementation để hai bên biến đổi độc lập.

## 3. Cấu trúc

```mermaid
classDiagram
    class Notification {
        <<abstract sealed, Abstraction>>
        -DeliveryChannel channel
        #compose(recipient) Message*
        +send(recipient) DeliveryReceipt
    }
    class AlertNotification {
        <<RefinedAbstraction>>
        -Severity severity
        -String description
    }
    class SummaryNotification {
        <<RefinedAbstraction>>
        -String title
        -List~String~ items
    }
    class DeliveryChannel {
        <<interface, Implementor>>
        +name() String
        +deliver(Message) DeliveryReceipt
    }
    class EmailChannel
    class SmsChannel
    class SlackChannel
    class Message {
        <<record>>
        recipient, subject, body
    }
    Notification <|-- AlertNotification
    Notification <|-- SummaryNotification
    Notification o--> DeliveryChannel : cầu nối
    DeliveryChannel <|.. EmailChannel
    DeliveryChannel <|.. SmsChannel
    DeliveryChannel <|.. SlackChannel
    Notification ..> Message : compose
    DeliveryChannel ..> Message
```

## 4. Phân tích cài đặt

Abstraction giữ cầu nối (tham chiếu `channel`) và cố định thuật toán; lớp con chỉ quyết định nội dung:

```java
public abstract sealed class Notification permits AlertNotification, SummaryNotification {
    private final DeliveryChannel channel;
    protected abstract Message compose(String recipient);
    public final DeliveryReceipt send(String recipient) {
        return channel.deliver(compose(recipient));
    }
}
```

`AlertNotification.compose` tạo tiêu đề `"[CRITICAL] Alert"`; `SummaryNotification.compose` kết xuất các gạch đầu dòng `"- item"`, hoặc "Nothing to report." khi danh sách rỗng, và sao chép danh sách bằng `List.copyOf`. Cả hai đều không biết việc gửi diễn ra thế nào.

Mỗi kênh tự giữ quy tắc và định dạng của mình, lấy `Message` chung làm hợp đồng:

```java
// SmsChannel: kiểm tra số điện thoại, cắt còn MAX_LENGTH = 160
if (text.length() > MAX_LENGTH) text = text.substring(0, MAX_LENGTH - 3) + "...";
// SlackChannel: đích phải bắt đầu bằng # hoặc @, nội dung là "*subject*\nbody"
```

`EmailChannel` yêu cầu recipient có `@` và định dạng `Subject: ...`. Kênh mới chỉ là một cài đặt khác của `DeliveryChannel` (test `customChannel` cắm vào một kênh ghi lại tin nhắn); loại thông báo mới là một lớp con khác của `Notification`.

## 5. Ví dụ sử dụng (`BridgeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant N as AlertNotification
    participant S as SmsChannel
    C->>N: send("+15551234567")
    N->>N: compose(recipient)
    N->>S: deliver(Message)
    S->>S: kiểm tra số, cắt còn 160
    S-->>N: DeliveryReceipt("sms", ...)
    N-->>C: receipt
```

```java
Notification alert = new AlertNotification(new SmsChannel(), Severity.CRITICAL, "Database primary is down");
Notification digest = new SummaryNotification(new SlackChannel(), "Nightly build",
        List.of("42 tests passed", "1 flaky test retried"));
alert.send("+15551234567");  digest.send("#ci");
```

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- M loại thông báo cộng N kênh chỉ tốn M+N lớp thay vì M x N.
- Hai hệ phân cấp phải được thiết kế từ đầu quanh một hợp đồng `Message` ổn định; hợp đồng chọn kém sẽ làm lộ chi tiết kênh (ở đây việc cắt SMS nằm trong kênh, không nằm trong notification).
- Không đáng nếu chỉ một chiều biến đổi; đa hình thường hoặc Strategy đơn giản hơn.
- Cạm bẫy: để abstraction dò kênh cụ thể (`instanceof`) sẽ phá vỡ cầu nối.
- `Notification` là `sealed`, nên thêm loại thông báo phải sửa danh sách `permits`; bỏ `sealed` nếu cần mở rộng tự do.

**Pattern liên quan:** Adapter (vá hai interface có sẵn; Bridge được thiết kế từ đầu); Strategy (cấu trúc giống nhưng mục đích là hoán đổi thuật toán); Abstract Factory có thể dựng đúng họ kênh.

## 7. Mã nguồn, test, cách chạy

- [`Notification`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/Notification.java), [`AlertNotification`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/AlertNotification.java), [`SummaryNotification`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/SummaryNotification.java)
- [`DeliveryChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/DeliveryChannel.java), [`EmailChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/EmailChannel.java), [`SmsChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/SmsChannel.java), [`SlackChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/SlackChannel.java)
- [`BridgeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/BridgeMain.java)
- [`NotificationBridgeTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/bridge/NotificationBridgeTest.java)

```bash
./gradlew test --tests NotificationBridgeTest
```
