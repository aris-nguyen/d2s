# ArrayList

## 1. Bài toán thực tế

Giỏ hàng được hiển thị theo thứ tự thêm vào, được đọc theo vị trí ở mỗi lần xem trang ("dòng 3", "trang 2/5"), còn việc sửa thì hiếm và chỉ đụng một dòng mỗi lần. Bạn cần đọc theo vị trí thật rẻ và duyệt nhanh; thỉnh thoảng phải dịch chuyển O(n) trên một danh sách ngắn thì không đáng kể.

## 2. Cấu trúc và lý do phù hợp

`ArrayList<T>` lưu phần tử trong một mảng `Object[]` liên tục cùng biến đếm `size`. Bộ nhớ liên tục cho truy cập theo chỉ số O(1) và tận dụng cache tốt. Việc tăng dung lượng được giấu sau `add`.

```mermaid
classDiagram
    class ListADT~T~ {
        <<interface>>
        size() int
        get(int) T
        add(int, T)
        removeAt(int) T
        indexOf(Object) int
    }
    class ArrayListADT~T~ {
        <<interface>>
    }
    class ArrayList~T~ {
        -Object[] elements
        -int size
        -int modCount
        +ensureCapacity(int)
        +trimToSize()
        +capacity() int
    }
    class ShoppingCart {
        -ArrayList~CartItem~ lines
        +addItem(CartItem)
        +page(int, int) Page
    }
    ListADT <|-- ArrayListADT
    ArrayListADT <|.. ArrayList
    ShoppingCart o-- ArrayList
```

## 3. Cách hoạt động

- **Bất biến:** phần tử nằm ở `elements[0..size-1]`; các ô từ `size` trở đi là `null` để đối tượng đã xóa được GC thu hồi.
- **Dung lượng mặc định** là 10 (`new ArrayList<>()`), hoặc tự chọn bằng `new ArrayList<>(capacity)`; dung lượng âm ném `IllegalArgumentException`.
- **Tăng trưởng:** khi `size == elements.length`, `growTo` cấp mảng mới có kích thước `max(1.5 x hiện tại, minCapacity)` (tối đa `Integer.MAX_VALUE - 8`) rồi sao chép. Nhờ vậy `addLast` có chi phí amortized O(1).
- **Chèn/xóa ở giữa** dùng `System.arraycopy` để dịch phần đuôi một ô, nên là O(n).
- **Iterator fail-fast:** mỗi thay đổi cấu trúc tăng `modCount`; iterator nhớ giá trị lúc bắt đầu và ném `ConcurrentModificationException` từ `next()` nếu khác. `set` không phải thay đổi cấu trúc.

```java
ArrayList<String> list = new ArrayList<>();
list.add("a");               // giống addLast
list.add(0, "z");            // dịch "a" sang phải: O(n)
list.ensureCapacity(1_000);  // chỉ cấp phát lại một lần khi nạp hàng loạt
list.trimToSize();           // bỏ phần dung lượng dư
```

Lỗi theo hợp đồng chung của `ListADT`: chỉ số sai ném `IndexOutOfBoundsException`, `removeFirst()`/`removeLast()` trên danh sách rỗng ném `NoSuchElementException`, cho phép phần tử `null`.

## 4. Độ phức tạp

| Thao tác | Chi phí |
|---|---|
| `get`, `set`, `size`, `isEmpty`, `capacity` | O(1) |
| `add` / `addLast`, `removeLast` | amortized O(1) / O(1) |
| `addFirst`, `add(index, e)`, `removeFirst`, `removeAt` | O(n) do dịch phần tử |
| `indexOf`, `contains`, `remove(Object)` | O(n) |
| `clear`, `ensureCapacity`, `trimToSize` | O(n) |

## 5. Ví dụ sử dụng: giỏ hàng

[`ShoppingCart`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/usecase/ShoppingCart.java) lưu các dòng `CartItem` trong một `ArrayList`.

- `addItem` tìm SKU bằng quét tuần tự. SKU mới được thêm bằng `addLast`; SKU đã có giữ nguyên vị trí và cộng dồn số lượng qua `lines.set(index, existing.withQuantity(...))`. Cùng SKU nhưng khác giá thì ném `IllegalArgumentException`.
- `updateQuantity(sku, 0)` xóa dòng bằng `removeAt`.
- `lineAt(i)` chỉ là `get(i)`, O(1).
- `page(pageNumber, pageSize)` sao chép một lát cắt vào `ArrayList` mới và trả về record [`Page`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/usecase/Page.java) (`totalPages()`, `hasNext()`). Trang vượt quá cuối trả về rỗng chứ không báo lỗi.

Tiền được giữ dưới dạng `long` cent trong record bất biến [`CartItem`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/usecase/CartItem.java); tổng tiền dùng `Math.addExact`/`multiplyExact` nên tràn số sẽ báo lỗi rõ ràng.

Mã nguồn chính: [`ArrayList.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/arraylist/ArrayList.java), [`ListADT.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/list/ListADT.java).

## 6. Cạm bẫy / khi nào KHÔNG nên dùng

- Chèn hoặc xóa thường xuyên ở đầu/giữa: mỗi lần dịch tới n phần tử. Hãy dùng [linked list](linked-list.md) hoặc [queue](queue.md).
- Tìm theo giá trị là O(n) (giỏ hàng quét để tìm SKU). Với tập lớn tra cứu theo id, hãy dùng [hash table](hash-table.md).
- Dung lượng có thể lớn hơn size sau khi tăng trưởng hoặc xóa; gọi `trimToSize()` nếu cần tiết kiệm bộ nhớ.
- Không thread-safe; đừng sửa khi đang duyệt (dùng vòng lặp theo chỉ số hoặc thu thập trước).

## 7. Chạy thử

```bash
./gradlew test --tests ArrayListTest
./gradlew test --tests ArrayListBehaviourTest
./gradlew test --tests ShoppingCartTest

# demo (task `run` của dự án chỉ chạy App, nên chạy trực tiếp class Main)
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.list.arraylist.usecase.ShoppingCartMain
```
