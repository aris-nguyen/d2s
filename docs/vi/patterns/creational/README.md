# Nhóm Creational

Các pattern kiểm soát cách đối tượng được tạo ra. Mỗi trang dựa trên code thật trong `app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/`.

| Pattern | Ý định | Tình huống thực tế | Trang |
|---|---|---|---|
| Singleton | Đúng một instance dùng chung, truy cập toàn cục | Cấu hình, feature flag và audit log toàn tiến trình | [singleton](singleton.md) |
| Builder | Dựng đối tượng phức tạp từng bước, đã kiểm tra và bất biến | HTTP request với header, query, body, timeout tùy chọn | [builder](builder.md) |
| Factory Method | Để lớp con chọn product cần tạo | Các service email, SMS, push dùng chung một quy trình gửi | [factory-method](factory-method.md) |
| Abstract Factory | Tạo các họ đối tượng liên quan | Bộ kit AWS hoặc GCP cho storage và queue tương ứng | [abstract-factory](abstract-factory.md) |
| Prototype | Tạo đối tượng bằng cách sao chép mẫu | Bản sao cá nhân hóa từ mẫu tài liệu gốc | [prototype](prototype.md) |

Xem thêm: [nhóm Structural](../structural/README.md).
