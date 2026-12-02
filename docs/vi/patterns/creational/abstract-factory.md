# Abstract Factory

## 1. Bài toán thực tế

Một dịch vụ hóa đơn lưu tài liệu vào object storage và thông báo mỗi lần lưu qua message queue. Khách hàng chạy trên AWS hoặc GCP, và hai nền tảng có quy tắc đặt tên cùng giới hạn khác nhau (S3 bucket so với GCS bucket, SQS queue so với Pub/Sub topic). Trộn S3 bucket với Pub/Sub topic, hoặc rải `if (provider == AWS)` khắp code nghiệp vụ, sẽ tạo ra cấu hình thiếu nhất quán và khó test.

## 2. Ý định (Intent)

Cung cấp giao diện để tạo các họ đối tượng liên quan mà không chỉ rõ lớp cụ thể, để các product của cùng một họ luôn được dùng cùng nhau.

## 3. Cấu trúc

```mermaid
classDiagram
    class CloudKit {
        <<interface, AbstractFactory>>
        +createStorage(name) ObjectStorage
        +createQueue(name) MessageQueue
        +provider() CloudProvider
    }
    class AwsCloudKit
    class GcpCloudKit
    class ObjectStorage {
        <<interface, AbstractProductA>>
        +put(key, content)
        +get(key) Optional~byte[]~
    }
    class MessageQueue {
        <<interface, AbstractProductB>>
        +publish(message)
        +poll() Optional~String~
    }
    class InMemoryStorage {
        <<package-private abstract>>
        #maxObjectSize() long
    }
    class InMemoryQueue {
        <<package-private abstract>>
        #maxMessageSize() int
    }
    class CloudKits {
        +forProvider(CloudProvider) CloudKit$
    }
    class DocumentArchiver {
        <<client>>
    }
    CloudKit <|.. AwsCloudKit
    CloudKit <|.. GcpCloudKit
    ObjectStorage <|.. InMemoryStorage
    MessageQueue <|.. InMemoryQueue
    InMemoryStorage <|-- S3Bucket
    InMemoryStorage <|-- GcsBucket
    InMemoryQueue <|-- SqsQueue
    InMemoryQueue <|-- PubSubTopic
    AwsCloudKit ..> S3Bucket
    AwsCloudKit ..> SqsQueue
    GcpCloudKit ..> GcsBucket
    GcpCloudKit ..> PubSubTopic
    CloudKits ..> CloudKit
    DocumentArchiver --> CloudKit
```

`S3Bucket`, `SqsQueue`, `GcsBucket` và `PubSubTopic` là các lớp lồng private bên trong từng kit cụ thể.

## 4. Phân tích cài đặt

`CloudKit` khai báo một factory method cho mỗi product trong họ. Mỗi kit cụ thể kiểm tra tên theo quy tắc của nhà cung cấp rồi trả về product riêng:

```java
// AwsCloudKit
public ObjectStorage createStorage(String name) {
    CloudKit.check(BUCKET.matcher(CloudKit.nonNull(name)).matches(),
            "S3 bucket names are 3-63 chars of lowercase letters, digits and hyphens: " + name);
    return new S3Bucket(name);
}
```

Hành vi chung (kiểm tra null, sao chép phòng thủ mảng byte, kiểm tra kích thước) nằm ở `InMemoryStorage` / `InMemoryQueue` (package-private); product của từng nhà cung cấp chỉ override giới hạn, ví dụ S3 mô phỏng 5 MiB, GCS 10 MiB, thông điệp SQS 256 K ký tự so với Pub/Sub 1 M. `CloudKits.forProvider` chọn họ bằng `switch` đầy đủ trên `CloudProvider`.

Client chỉ phụ thuộc vào interface:

```java
public DocumentArchiver(CloudKit kit, String bucketName, String queueName) {
    this.storage = kit.createStorage(bucketName);
    this.events = kit.createQueue(queueName);
}
```

## 5. Ví dụ sử dụng (`AbstractFactoryMain`)

```mermaid
sequenceDiagram
    participant M as Main
    participant K as CloudKits
    participant A as DocumentArchiver
    participant F as CloudKit (AWS/GCP)
    M->>K: forProvider(AWS)
    K-->>M: AwsCloudKit
    M->>A: new DocumentArchiver(kit, "acme-invoices", "invoice-events")
    A->>F: createStorage / createQueue
    M->>A: archive("inv-1001", "Invoice total: 42.00")
    A->>F: storage.put + queue.publish("archived:inv-1001")
    M->>A: read("inv-1001"), nextEvent()
```

Bản demo lặp qua `CloudProvider.values()` và chạy cùng một đoạn code cho AWS và GCP; chỉ có kit khác nhau.

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Đảm bảo các product tương thích với nhau và cô lập quy tắc từng nhà cung cấp khỏi code nghiệp vụ.
- Thêm loại product mới (ví dụ `SecretStore`) buộc phải sửa `CloudKit` và mọi kit cụ thể. Thêm họ mới (Azure) thì dễ.
- Thừa thãi nếu chỉ có một loại product: dùng Factory Method hoặc factory đơn giản.
- Cạm bẫy: để lộ lớp cụ thể. Hãy giữ product sau interface và các lớp nền in-memory ở mức package-private như đã làm ở đây.
- Client SDK thật thường tốn kém khi tạo; cân nhắc cache kit (ở đây kit không có trạng thái) thay vì tạo lại.

**Pattern liên quan:** Factory Method (mỗi `create*` là một factory method); Singleton (kit thường là singleton); Bridge (cũng tách abstraction khỏi implementation).

## 7. Mã nguồn, test, cách chạy

- [`CloudKit`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/CloudKit.java), [`AwsCloudKit`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/AwsCloudKit.java), [`GcpCloudKit`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/GcpCloudKit.java), [`CloudKits`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/CloudKits.java)
- [`DocumentArchiver`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/DocumentArchiver.java)
- [`AbstractFactoryMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/AbstractFactoryMain.java)
- [`CloudKitTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/CloudKitTest.java)

```bash
./gradlew test --tests CloudKitTest
```
