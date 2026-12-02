# Cấu trúc dữ liệu (dsa)

Các cài đặt Java 21 tự viết, có kiểm thử, cho những cấu trúc dữ liệu cốt lõi, mỗi cấu trúc đi kèm một bài toán thực tế. Mã nguồn nằm ở [`app/src/main/java/io/github/arisnguyen/d2s/dsa`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/). Bản tiếng Anh: [docs/en/dsa](../../en/dsa/README.md).

| Cấu trúc | Tóm tắt một dòng | Trang |
|---|---|---|
| ArrayList | Mảng co giãn: đọc theo chỉ số O(1), dùng cho giỏ hàng có phân trang. | [arraylist.md](arraylist.md) |
| Linked list | Chuỗi node đơn (hàng đợi phát nhạc) và đôi (lịch sử trình duyệt với cursor). | [linked-list.md](linked-list.md) |
| Stack | LIFO trên mảng: undo/redo và kiểm tra dấu ngoặc. | [stack.md](stack.md) |
| Queue | FIFO dạng linked list hoặc ring buffer cố định: bộ điều phối ticket hỗ trợ. | [queue.md](queue.md) |
| Hash table | Separate chaining và open addressing (linear, quadratic, double hashing): session, đếm từ, chỉ mục SKU. | [hash-table.md](hash-table.md) |
| Binary search tree | Tập có thứ tự với floor/ceiling/range/largest: tìm theo giá và bảng xếp hạng. | [binary-search-tree.md](binary-search-tree.md) |

## Độ phức tạp tổng quan

n = kích thước, h = chiều cao cây, k = kích thước kết quả. "Kỳ vọng" giả định hàm băm tốt.

| Cấu trúc | Truy cập theo chỉ số / khóa | Thêm | Xóa | Tìm theo giá trị | Ghi chú |
|---|---|---|---|---|---|
| ArrayList | O(1) | O(1) amortized ở cuối; O(n) nơi khác | O(1) ở cuối; O(n) nơi khác | O(n) | tăng 1.5x |
| SinglyLinkedList | O(n) | O(1) ở đầu/cuối | O(1) ở đầu; O(n) ở cuối/giữa | O(n) | `removeLast` là O(n) |
| DoublyLinkedList | O(min(i, n-i)) | O(1) ở hai đầu | O(1) ở hai đầu | O(n) | cursor di chuyển O(1) |
| Stack (`ArrayBasedStack`) | đỉnh: O(1) | `push` amortized O(1) | `pop` O(1) | - | LIFO |
| LinkedListQueue | `peek` O(1) | O(1) | O(1) | - | không giới hạn |
| CircularArrayQueue | `peek` O(1) | O(1) xấu nhất | O(1) xấu nhất | - | có giới hạn, `offer` trả `false` khi đầy |
| Hash table (cả hai loại) | kỳ vọng O(1), xấu nhất O(n) | kỳ vọng O(1) amortized | kỳ vọng O(1) | - | không thứ tự; resize nhân đôi |
| BinarySearchTree | O(h) | O(h) | O(h) | O(h) | `range` O(h + k); không cân bằng, h có thể tới n |

## Chạy thử

```bash
./gradlew test                      # toàn bộ test
./gradlew test --tests <TestClass>  # một class, ví dụ ArrayListTest
./gradlew classes
java -cp app/build/classes/java/main <ten.day.du.cua.MainClass>   # demo; `./gradlew run` chỉ chạy App
```
