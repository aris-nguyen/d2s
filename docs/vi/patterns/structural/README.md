# Nhóm Structural

Các pattern ghép lớp và đối tượng thành cấu trúc lớn hơn. Mỗi trang dựa trên code thật trong `app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/`.

| Pattern | Ý định | Tình huống thực tế | Trang |
|---|---|---|---|
| Adapter | Làm interface không tương thích khớp với interface client mong đợi | `PaymentGateway` hiện đại bọc dịch vụ thanh toán XML cũ | [adapter](adapter.md) |
| Bridge | Cho abstraction và implementation biến đổi độc lập | Thông báo cảnh báo và tóm tắt qua email, SMS, Slack | [bridge](bridge.md) |
| Composite | Đối xử đồng nhất với đối tượng đơn và nhóm | Sản phẩm và combo lồng nhau có giảm giá trong catalog | [composite](composite.md) |
| Decorator | Thêm trách nhiệm động bằng cách bọc | API client có auth header, retry và logging | [decorator](decorator.md) |
| Facade | Một interface đơn giản cho hệ thống con | Checkout điều phối kho, thanh toán, vận chuyển kèm rollback | [facade](facade.md) |
| Flyweight | Chia sẻ trạng thái nhỏ để tiết kiệm bộ nhớ | Hàng nghìn marker bản đồ dùng chung vài kiểu icon | [flyweight](flyweight.md) |
| Proxy | Đại diện thay thế để kiểm soát truy cập | Video service lazy, có cache và kiểm soát quyền | [proxy](proxy.md) |

Xem thêm: [nhóm Creational](../creational/README.md).
