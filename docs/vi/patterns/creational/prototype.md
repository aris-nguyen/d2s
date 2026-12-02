# Prototype

## 1. Bài toán thực tế

Đội marketing duy trì một mẫu email "welcome" gồm tiêu đề, nội dung có placeholder `{{name}}`, header và tệp đính kèm (một PDF hướng dẫn). Với mỗi người dùng mới, hệ thống cần một bản sao riêng, được cá nhân hóa và có thể thêm tệp đính kèm, trong khi mẫu gốc vẫn nguyên vẹn. Dựng lại mẫu từ đầu mỗi lần thì lãng phí; còn chia sẻ chung một tham chiếu thì chỉnh sửa của người này sẽ lọt sang email của người khác.

## 2. Ý định (Intent)

Tạo đối tượng mới bằng cách sao chép một instance mẫu, để nơi gọi có đối tượng độc lập mà không cần biết cách dựng chúng.

## 3. Cấu trúc

```mermaid
classDiagram
    class Prototype~T~ {
        <<interface>>
        +copy() T
    }
    class DocumentTemplate {
        -String subject
        -String body
        -Map headers
        -List~Attachment~ attachments
        +header(name, value) DocumentTemplate
        +attach(Attachment) DocumentTemplate
        +render(Map values) DocumentTemplate
        +copy() DocumentTemplate
    }
    class Attachment {
        -String fileName
        -byte[] content
        +copy() Attachment
    }
    class TemplateRegistry {
        -Map templates
        +register(key, template)
        +create(key) DocumentTemplate
        +keys() Set~String~
    }
    Prototype <|.. DocumentTemplate
    Prototype <|.. Attachment
    DocumentTemplate o-- Attachment
    TemplateRegistry o-- DocumentTemplate : bản gốc
```

`Prototype<T extends Prototype<T>>` có phương thức `T copy()`; `DocumentTemplate` và `Attachment` là các prototype cụ thể; `TemplateRegistry` là nơi quản lý prototype.

## 4. Phân tích cài đặt

Bản sao là deep copy: các phần có thể thay đổi (danh sách attachment và mảng byte của từng attachment) được sao chép, không chia sẻ.

```java
public DocumentTemplate copy() {
    DocumentTemplate clone = new DocumentTemplate(subject, body);
    clone.headers.putAll(headers);
    for (Attachment a : attachments) {
        clone.attachments.add(a.copy());
    }
    return clone;
}
```

`Attachment` clone `byte[]` khi khởi tạo, trong `content()` và trong `copy()`. Vì `copy()` dùng constructor chứ không dùng `Object.clone()`, nên tránh được cái bẫy của `Cloneable`. `render(values)` sao chép trước rồi mới thay các placeholder `{{key}}` trên bản sao, ném `IllegalArgumentException` nếu thiếu giá trị.

Registry bảo vệ bản gốc ở cả hai phía:

```java
public void register(String key, DocumentTemplate template) {
    if (templates.putIfAbsent(key, template.copy()) != null) { throw new IllegalStateException(...); }
}
public DocumentTemplate create(String key) { ... return master.copy(); }
```

Lưu một bản sao khi đăng ký nghĩa là người đăng ký không thể làm hỏng bản gốc sau đó; trả bản sao khi `create` nghĩa là người dùng cũng không thể.

## 5. Ví dụ sử dụng (`PrototypeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant R as TemplateRegistry
    participant M as bản gốc "welcome"
    C->>R: create("welcome")
    R->>M: copy()
    M-->>R: deep copy
    R-->>C: bản sao
    C->>C: render({name: Ada, product: d2s})
    C->>C: attach(coupon.txt)
```

```java
DocumentTemplate forAda = registry.create("welcome").render(Map.of("name", "Ada", "product", "d2s"));
forAda.attach(new Attachment("coupon.txt", "10% off".getBytes(StandardCharsets.UTF_8)));
DocumentTemplate forGrace = registry.create("welcome").render(Map.of("name", "Grace", "product", "d2s"));
// Ada: 2 attachment, Grace: 1, tiêu đề bản gốc vẫn là "Welcome, {{name}}!"
```

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Cách rẻ để có đối tượng đã cấu hình sẵn mà không cần một lớp con cho mỗi biến thể, mỗi bản sao có trạng thái độc lập.
- Deep copy là phần khó: thêm trường mutable mới mà quên cập nhật `copy()` thì các bản sao sẽ ngầm chia sẻ trạng thái. Các test (`copyMutationDoesNotLeak`, `originalMutationDoesNotLeak`) canh chừng điều này.
- Không dùng khi đối tượng rẻ để tạo hoặc bất biến: constructor hay record là đủ (đối tượng bất biến có thể chia sẻ trực tiếp).
- Tránh `Cloneable`/`Object.clone()`; phương thức `copy()` tường minh rõ ràng và an toàn hơn.
- Đối tượng có tham chiếu vòng hoặc giữ tài nguyên ngoài (socket, file) rất khó sao chép.

**Pattern liên quan:** Builder (`ApiRequest.toBuilder()` là biến thể sao chép rồi sửa); Abstract Factory/Factory Method (có thể cài bằng prototype); cấu trúc Composite hoặc Decorator phức tạp thường hưởng lợi từ việc clone.

## 7. Mã nguồn, test, cách chạy

- [`Prototype`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/Prototype.java)
- [`DocumentTemplate`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/DocumentTemplate.java), [`Attachment`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/Attachment.java)
- [`TemplateRegistry`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/TemplateRegistry.java)
- [`PrototypeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/PrototypeMain.java)
- [`DocumentTemplateTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/prototype/DocumentTemplateTest.java)

```bash
./gradlew test --tests DocumentTemplateTest
```
