# Behavioral patterns (nhóm hành vi)

Nhóm behavioral mô tả cách các đối tượng cộng tác và phân chia trách nhiệm. Mỗi trang có cùng dàn ý: bài toán thực tế, ý định, cấu trúc (Mermaid), phân tích cài đặt, ví dụ sử dụng, đánh đổi, và liên kết tới mã nguồn và test. Bản tiếng Anh nằm ở [`docs/en/patterns/behavioral`](../../../en/patterns/behavioral/README.md).

| Pattern | Ý định | Tình huống thực tế | Trang |
|---|---|---|---|
| Chain of Responsibility | Chuyển yêu cầu qua các handler cho đến khi bị từ chối hoặc tất cả chấp nhận | Kiểm tra đơn hàng: xác thực, vai trò, rate limit, giỏ hàng, tồn kho | [chain-of-responsibility](./chain-of-responsibility.md) |
| Command | Đóng gói yêu cầu thành đối tượng để undo, redo và audit | Thêm/hủy món trong giỏ hàng với undo stack và audit log | [command](./command.md) |
| Interpreter | Định nghĩa ngữ pháp và đánh giá các câu của nó | Luật điều kiện khuyến mãi viết dạng văn bản | [interpreter](./interpreter.md) |
| Iterator | Duyệt tập hợp mà không lộ cấu trúc bên trong | Duyệt lazy API lịch sử đơn hàng phân trang | [iterator](./iterator.md) |
| Mediator | Tập trung cách một nhóm đối tượng giao tiếp | Phòng chat với broadcast, nhắn riêng và quản lý thành viên | [mediator](./mediator.md) |
| Memento | Lưu và khôi phục trạng thái mà không phá đóng gói | Snapshot của editor với lịch sử undo/redo giới hạn | [memento](./memento.md) |
| Observer | Tự động thông báo bên phụ thuộc khi có sự kiện | Sự kiện đơn hàng gửi tới dịch vụ email và kho | [observer](./observer.md) |
| State | Đổi hành vi khi trạng thái nội bộ đổi | Vòng đời đơn hàng: created, paid, shipped, delivered, cancelled | [state](./state.md) |
| Strategy | Làm cho họ thuật toán thay thế được cho nhau | Phương thức thanh toán và chính sách phí ship khi checkout | [strategy](./strategy.md) |
| Template Method | Cố định khung thuật toán, lớp con điền các bước | Import danh bạ từ CSV và JSON với chung một luồng | [template-method](./template-method.md) |
| Visitor | Thêm thao tác cho phân cấp class mà không sửa nó | Thuế, phí ship và nhãn trên các món trong giỏ | [visitor](./visitor.md) |

Mã nguồn: [`app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/). Chạy toàn bộ test:

```bash
./gradlew test --tests 'io.github.arisnguyen.d2s.pattern.behavioral.*'
```
