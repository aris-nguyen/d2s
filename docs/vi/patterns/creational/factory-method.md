# Factory Method

## 1. Bài toán thực tế

Một cửa hàng gửi thông báo đơn hàng qua email, SMS và push. Mọi kênh đều theo cùng quy trình (kiểm tra, ghi log "sending", gửi, ghi log "delivered"), nhưng mỗi kênh có quy tắc riêng (định dạng email, số điện thoại E.164, SMS tối đa 160 ký tự, tiêu đề push tối đa 65 ký tự) và bộ gửi riêng. Nếu copy quy trình cho từng kênh, phần log và xử lý lỗi sẽ dần lệch nhau.

## 2. Ý định (Intent)

Định nghĩa một giao diện để tạo đối tượng nhưng để lớp con quyết định khởi tạo lớp cụ thể nào, nhờ đó thuật toán chung không phụ thuộc vào product cụ thể.

## 3. Cấu trúc

```mermaid
classDiagram
    class NotificationService {
        <<abstract, Creator>>
        #createSender() NotificationSender*
        #validate(Notification)*
        +channel() Channel*
        +send(Notification) DeliveryReceipt
    }
    class EmailNotificationService
    class SmsNotificationService
    class PushNotificationService
    class NotificationSender {
        <<sealed interface, Product>>
        +deliver(Notification) DeliveryReceipt
    }
    class EmailSender
    class SmsSender
    class PushSender
    NotificationService <|-- EmailNotificationService
    NotificationService <|-- SmsNotificationService
    NotificationService <|-- PushNotificationService
    NotificationSender <|.. EmailSender
    NotificationSender <|.. SmsSender
    NotificationSender <|.. PushSender
    EmailNotificationService ..> EmailSender : createSender()
    SmsNotificationService ..> SmsSender : createSender()
    PushNotificationService ..> PushSender : createSender()
    NotificationService ..> NotificationSender : dùng
```

## 4. Phân tích cài đặt

`NotificationService.send` là một template `final`: kiểm tra, ghi log, gọi factory method, ghi log kết quả.

```java
public final DeliveryReceipt send(Notification notification) {
    try { validate(notification); }
    catch (InvalidNotificationException e) {
        log.accept("[" + channel() + "] rejected: " + e.getMessage());
        throw e;
    }
    log.accept("[" + channel() + "] sending to " + notification.recipient());
    DeliveryReceipt receipt = createSender().deliver(notification);
    log.accept("[" + channel() + "] delivered " + receipt.messageId());
    return receipt;
}
```

Lớp con cung cấp các điểm biến thể. `SmsNotificationService` trả về product và quy tắc riêng của nó:

```java
@Override protected NotificationSender createSender() { return new SmsSender(); }
@Override protected void validate(Notification n) {
    require(E164.matcher(n.recipient()).matches(), "invalid phone number (E.164 expected): " + n.recipient());
    require(n.body().length() <= MAX_LENGTH, "sms body exceeds " + MAX_LENGTH + " characters");
}
```

`NotificationSender` là `sealed interface permits EmailSender, SmsSender, PushSender`, nên tập product là đóng và được compiler kiểm tra. Mỗi sender trả về `DeliveryReceipt` với id như `sms-1`.

## 5. Ví dụ sử dụng (`FactoryMethodMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant S as SmsNotificationService
    participant P as SmsSender
    C->>S: send(notification)
    S->>S: validate()
    S->>S: log "sending"
    S->>S: createSender()
    S->>P: deliver(notification)
    P-->>S: DeliveryReceipt(SMS, "sms-1", ...)
    S-->>C: receipt
```

Bản demo giữ các service trong `List<NotificationService>` và gọi cùng một `send` cho từng cái. Gửi địa chỉ email qua SMS service sẽ ghi log `rejected` và ném `InvalidNotificationException`.

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Thêm kênh mới chỉ cần một service và một sender mới, không phải sửa `NotificationService`.
- Mỗi product một lớp con có thể làm số lớp phình ra. Nếu product được chọn từ giá trị lúc chạy và không có quy trình chung, một static factory hay `switch` (như `CloudKits.forProvider`) đơn giản hơn.
- Cạm bẫy: gọi phương thức có thể override trong constructor. Ở đây `createSender()` được gọi mỗi lần gửi, không phải trong constructor.
- Đặt `send` là `final` để không ai override và bỏ qua bước kiểm tra.

**Pattern liên quan:** Template Method (`send` chính là template, factory method là một bước); Abstract Factory (một họ các factory method); Prototype là lựa chọn thay thế dùng clone thay vì kế thừa.

## 7. Mã nguồn, test, cách chạy

- [`NotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/NotificationService.java)
- [`SmsNotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/SmsNotificationService.java), [`EmailNotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/EmailNotificationService.java), [`PushNotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/PushNotificationService.java)
- [`NotificationSender`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/NotificationSender.java)
- [`FactoryMethodMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/FactoryMethodMain.java)
- [`NotificationServiceTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/NotificationServiceTest.java)

```bash
./gradlew test --tests NotificationServiceTest
```
