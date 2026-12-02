# Adapter

## 1. Bài toán thực tế

Code checkout làm việc với interface `PaymentGateway` hiện đại, dùng request có kiểu (số tiền `BigDecimal`, `Currency`). Công ty vẫn phụ thuộc vào một bộ xử lý thanh toán cũ chỉ nhận chuỗi XML và trả lời bằng một chuỗi XML khác, với các từ trạng thái riêng (`SUCCESS`, `FAILED`, `ERROR`) và mã giao dịch giữ chỗ `NONE`. Viết lại hệ thống cũ là bất khả thi, và rải việc dựng/phân tích XML khắp code checkout sẽ gắn chặt nó vào định dạng cũ mãi mãi.

## 2. Ý định (Intent)

Chuyển interface của một lớp có sẵn thành interface mà client mong đợi, để các lớp có interface không tương thích vẫn làm việc cùng nhau được.

## 3. Cấu trúc

```mermaid
classDiagram
    class PaymentGateway {
        <<interface, Target>>
        +processPayment(PaymentRequest) PaymentResponse
    }
    class XmlPaymentGatewayAdapter {
        <<Adapter>>
        -LegacyXmlPaymentService legacyService
        +processPayment(PaymentRequest) PaymentResponse
        -toXml(PaymentRequest) String
        -fromXml(String) PaymentResponse
    }
    class LegacyXmlPaymentService {
        <<Adaptee>>
        +executeXmlTransaction(String xml) String
    }
    class PaymentRequest {
        <<record>>
    }
    class PaymentResponse {
        <<record>>
        +isSuccess() boolean
    }
    class PaymentGatewayException
    PaymentGateway <|.. XmlPaymentGatewayAdapter
    XmlPaymentGatewayAdapter --> LegacyXmlPaymentService : ủy quyền (composition)
    XmlPaymentGatewayAdapter ..> PaymentRequest
    XmlPaymentGatewayAdapter ..> PaymentResponse
    XmlPaymentGatewayAdapter ..> PaymentGatewayException : ném
```

Đây là object adapter: adaptee được giữ bằng composition chứ không kế thừa.

## 4. Phân tích cài đặt

`processPayment` là phép dịch hai chiều quanh một lời gọi ủy quyền:

```java
public PaymentResponse processPayment(PaymentRequest request) {
    Objects.requireNonNull(request, "request must not be null");
    return fromXml(legacyService.executeXmlTransaction(toXml(request)));
}
```

`toXml` chuẩn hóa số tiền theo số chữ số thập phân của tiền tệ (`setScale(request.currency().getDefaultFractionDigits(), HALF_EVEN)`, nên JPY không có phần thập phân) và escape `&`, `<`, `>` trong văn bản tự do. `fromXml` ánh xạ từ vựng cũ sang mô hình miền: mọi giá trị khác `SUCCESS` thành `Status.DECLINED`, giá trị giữ chỗ `NONE` thành mã giao dịch rỗng, và thiếu `<status>` sẽ ném `PaymentGatewayException` kèm payload gốc. `PaymentRequest` và `PaymentResponse` là record có compact constructor từ chối giá trị sai, nên dữ liệu xấu không bao giờ tới được dịch vụ cũ.

Adaptee không bị sửa; nó vẫn chỉ có `executeXmlTransaction(String)`.

## 5. Ví dụ sử dụng (`AdapterMain`)

```mermaid
sequenceDiagram
    participant C as Code checkout
    participant A as XmlPaymentGatewayAdapter
    participant L as LegacyXmlPaymentService
    C->>A: processPayment(PaymentRequest)
    A->>A: toXml(request)
    A->>L: executeXmlTransaction("<payment>...</payment>")
    L-->>A: "<response><status>SUCCESS</status>..."
    A->>A: fromXml(xml)
    A-->>C: PaymentResponse(SUCCESS, "LEGACY-xxxx")
```

```java
PaymentGateway gateway = new XmlPaymentGatewayAdapter(new LegacyXmlPaymentService());
PaymentResponse response = gateway.processPayment(
        PaymentRequest.of("ORD-1001", "150.00", "USD", "alice@example.com"));
```

Client chỉ biết `PaymentGateway`; sau này thay hệ thống cũ chỉ cần viết một cài đặt mới của cùng interface.

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Cô lập định dạng cũ trong một lớp, giữ miền sạch; mỗi phía test riêng được (`PaymentGatewayAdapterTest` kiểm tra cả XML đã gửi lẫn kết quả được ánh xạ).
- Phân tích XML thủ công (`indexOf`) đủ cho định dạng cố định của demo nhưng mong manh; môi trường thật nên dùng parser XML đúng nghĩa.
- Adapter có thể che giấu sự lệch ngữ nghĩa (ở đây "ERROR" của hệ thống cũ được báo là `DECLINED`); hãy quyết định có chủ đích cách ánh xạ lỗi và khi nào ném exception.
- Không dùng adapter khi bạn kiểm soát cả hai phía; hãy đổi interface. Không dùng để thêm hành vi (đó là Decorator) hay đơn giản hóa nhiều lớp (đó là Facade).

**Pattern liên quan:** Decorator (cùng interface, thêm hành vi); Proxy (cùng interface, kiểm soát truy cập); Facade (interface mới đơn giản hơn trên một hệ thống con); Bridge (thiết kế từ đầu, không vá về sau).

## 7. Mã nguồn, test, cách chạy

- [`PaymentGateway`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/PaymentGateway.java)
- [`XmlPaymentGatewayAdapter`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/XmlPaymentGatewayAdapter.java)
- [`LegacyXmlPaymentService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/LegacyXmlPaymentService.java)
- [`AdapterMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/AdapterMain.java)
- [`PaymentGatewayAdapterTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/adapter/PaymentGatewayAdapterTest.java)

```bash
./gradlew test --tests PaymentGatewayAdapterTest
```
