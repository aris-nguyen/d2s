# Template Method

## 1. Bài toán thực tế

Một CRM cần import danh bạ từ file CSV và từ payload JSON. Luồng xử lý giống hệt nhau: parse đầu vào, kiểm tra từng dòng, chuẩn hóa, lưu và báo cáo dòng nào lỗi. Chỉ phần parse khác nhau theo định dạng. Copy-paste vòng lặp vào từng importer sẽ lặp lại xử lý lỗi và dễ lệch nhau.

## 2. Ý định (Intent)

Định nghĩa bộ khung của một thuật toán trong lớp cha và để lớp con điền các bước cụ thể mà không đổi cấu trúc thuật toán.

## 3. Cấu trúc

```mermaid
classDiagram
    class ContactImporter {
        <<abstract>>
        +importFrom(String) ImportReport
        #parse(String)* List~RawRecord~
        #validate(RawRecord)
        #transform(RawRecord) Contact
        #beforeImport()
        #afterImport(ImportReport)
    }
    class CsvContactImporter {
        #parse(String) List~RawRecord~
    }
    class JsonContactImporter {
        #parse(String) List~RawRecord~
    }
    class RawRecord {
        <<record>>
    }
    class Contact {
        <<record>>
    }
    class ImportReport {
        <<record>>
    }
    ContactImporter <|-- CsvContactImporter
    ContactImporter <|-- JsonContactImporter
    ContactImporter ..> RawRecord
    ContactImporter ..> Contact
    ContactImporter ..> ImportReport
```

| Vai trò GoF | Thành phần |
|---|---|
| AbstractClass | `ContactImporter` |
| Template method | `importFrom(String)` (`public final`) |
| Primitive operation (bắt buộc) | `parse(String)` (abstract) |
| Hook (tùy chọn, có mặc định) | `validate`, `transform`, `beforeImport`, `afterImport` |
| ConcreteClass | `CsvContactImporter`, `JsonContactImporter` |

```mermaid
sequenceDiagram
    participant C as Client
    participant I as ContactImporter (template)
    participant S as Lớp con
    C->>I: importFrom(source)
    I->>S: beforeImport()
    I->>S: parse(source)
    loop mỗi RawRecord
        I->>S: validate(row)
        I->>S: transform(row)
        I->>I: sink.accept(contact)
    end
    I->>S: afterImport(report)
    I-->>C: ImportReport
```

## 4. Phân tích cài đặt

Template method là `final`, nên lớp con không thể đổi thứ tự hay bỏ bước. Nó cũng nắm chính sách lỗi: một dòng xấu không bao giờ làm dừng cả lần import.

```java
public final ImportReport importFrom(String source) {
    beforeImport();
    List<RawRecord> rows = List.copyOf(parse(source));
    for (RawRecord row : rows) {
        try {
            validate(row);
            sink.accept(transform(row));
            imported++;
        } catch (IllegalArgumentException | IllegalStateException e) {
            errors.add(new ImportReport.RowError(row.rowNumber(), e.getMessage()));
        }
    }
    ...
}
```

`parse` là bước abstract duy nhất. `CsvContactImporter` đọc dòng header rồi ánh xạ mỗi dòng sau thành `RawRecord`; `JsonContactImporter` dùng hai regex cho mảng phẳng các object có giá trị chuỗi (parser cố ý rất nhỏ, không phải thư viện JSON đầy đủ). Nguồn sai cấu trúc sẽ ném `ImportParseException` trước khi xử lý dòng nào.

`validate` (tên không rỗng, email có đúng một `@`) và `transform` (trim, email chữ thường) có mặc định hợp lý, còn `beforeImport` / `afterImport` là hook rỗng. Lớp con chỉ override phần cần thiết; test override `validate` để chỉ cho phép `corp.com` và dùng hook để ghi lại lời gọi. Đích lưu được inject dưới dạng `Consumer<Contact>` sink, nên sink lỗi (`IllegalStateException`, như trùng lặp) cũng được báo thành lỗi dòng.

## 5. Ví dụ sử dụng

Từ `TemplateMethodMain`:

```java
List<Contact> store = new ArrayList<>();
ImportReport csv = new CsvContactImporter(store::add).importFrom("""
        name,email
        Ada Lovelace,ADA@Example.com
        ,missing-name@example.com
        Bob,not-an-email
        """);
// imported 1/3, lỗi: dòng 2 "name is required", dòng 3 "invalid email: 'not-an-email'"

ImportReport json = new JsonContactImporter(store::add).importFrom(
        "[{\"name\":\"Grace\",\"email\":\"grace@example.com\"}]");
```

## 6. Đánh đổi, cạm bẫy

- Kế thừa ràng buộc lớp con với lớp cha: đổi hợp đồng của hook có thể làm hỏng mọi lớp con. Giữ ít hook và ghi rõ hợp đồng.
- Override hook như `validate` mà không gọi `super.validate` sẽ lặng lẽ bỏ các kiểm tra mặc định; test gọi `super` trước.
- Chỉ `IllegalArgumentException` và `IllegalStateException` được chuyển thành lỗi dòng; exception khác làm dừng import, đây là ranh giới có chủ ý giữa dữ liệu xấu và bug.
- Số dòng đếm theo dòng dữ liệu bắt đầu từ 1, không phải số dòng vật lý (header CSV không tính).
- KHÔNG dùng khi sự khác biệt nên biểu diễn bằng kết hợp (truyền một đối tượng `Parser`), hoặc khi chỉ có một cài đặt.
- Liên quan: Strategy (kết hợp thay vì kế thừa), Factory Method (`parse` là một bước kiểu factory), hook method.

## 7. Mã nguồn và test

- Mã nguồn: [`templatemethod/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/)
- Demo: [`TemplateMethodMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/TemplateMethodMain.java)
- Test: [`TemplateMethodTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/templatemethod/TemplateMethodTest.java)

```bash
./gradlew test --tests TemplateMethodTest
```
