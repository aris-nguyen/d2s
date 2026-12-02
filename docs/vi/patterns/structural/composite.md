# Composite

## 1. Bài toán thực tế

Một cửa hàng online bán sản phẩm lẻ và các gói combo ("Work-from-home kit"), và combo có thể chứa combo khác ("Cable pack") với mức giảm giá riêng. Giỏ hàng, hóa đơn và trang danh mục đều cần giá và bảng chi tiết để in. Nếu mỗi chỗ gọi đều phải kiểm tra "đây là sản phẩm hay combo?" rồi tự đệ quy, code sẽ nhanh chóng trở nên mong manh.

## 2. Ý định (Intent)

Ghép các đối tượng thành cấu trúc cây và cho phép client đối xử đồng nhất với đối tượng đơn lẻ lẫn tổ hợp.

## 3. Cấu trúc

```mermaid
classDiagram
    class CatalogItem {
        <<sealed interface, Component>>
        +name() String
        +price() BigDecimal
        +products() Stream~Product~
        +describe() String
        +render(StringBuilder, depth)
    }
    class Product {
        <<record, Leaf>>
        name, listPrice
    }
    class Bundle {
        <<record, Composite>>
        name, discountPercent
        items: List~CatalogItem~
        +of(name, discount, items...) Bundle$
    }
    CatalogItem <|.. Product
    CatalogItem <|.. Bundle
    Bundle o-- CatalogItem : các con
```

`CatalogItem permits Product, Bundle`, nên hệ phân cấp là đóng và `switch` trên nó có thể đầy đủ (exhaustive).

## 4. Phân tích cài đặt

Hai loại nút cùng cài các thao tác giống nhau; lá trả lời trực tiếp còn composite tổng hợp câu trả lời của các con.

```java
// Product (leaf)
public BigDecimal price() { return listPrice; }
public Stream<Product> products() { return Stream.of(this); }

// Bundle (composite)
public BigDecimal price() {
    BigDecimal total = items.stream().map(CatalogItem::price).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal factor = HUNDRED.subtract(discountPercent).divide(HUNDRED);
    return total.multiply(factor).setScale(2, RoundingMode.HALF_UP);
}
public Stream<Product> products() { return items.stream().flatMap(CatalogItem::products); }
```

Vì `price()` của nút con đã gồm giảm giá của chính nó, việc lồng nhau hoạt động ở độ sâu bất kỳ. `render(sb, depth)` thụt lề theo độ sâu và `describe()` tạo cây để in. Tính bất biến được áp dụng: `Bundle` sao chép các con bằng `List.copyOf` (từ chối phần tử `null`), yêu cầu ít nhất một mục và mức giảm trong khoảng 0..100; `Product` làm tròn giá 2 chữ số thập phân và từ chối giá âm. Interface không có `add`/`remove`, nên client không thể sửa cây đã nhận.

## 5. Ví dụ sử dụng (`CompositeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant K as Bundle "Work-from-home kit" (10%)
    participant P as Bundle "Cable pack" (20%)
    C->>K: price()
    K->>K: Laptop 1200 + Desk 450
    K->>P: price()
    P-->>K: (15 + 60) * 0.80 = 60.00
    K-->>C: (1200 + 450 + 60) * 0.90 = 1539.00
```

```java
CatalogItem kit = Bundle.of("Work-from-home kit", "10",
        Product.of("Laptop", "1200"), Product.of("Standing desk", "450"),
        Bundle.of("Cable pack", "20", Product.of("HDMI cable", "15"), Product.of("USB-C hub", "60")));
kit.describe();   // cây có thụt lề
kit.price();      // 1539.00
```

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Client không còn kiểm tra kiểu hay đệ quy; hành vi composite mới (`price`, `products`) được thêm ở một chỗ cho mỗi loại nút.
- Thiết kế chỉ đặt các thao tác chung lên interface (biến thể "an toàn"), nên lá không phải mang các phương thức `add`/`remove` vô nghĩa.
- Cạm bẫy: chu trình. Vì bundle bất biến và dựng từ dưới lên nên không thể chứa chính nó; với cây có thể thay đổi bạn phải tự chặn.
- Với cây rất lớn, mỗi lần gọi đều tính lại giá; hãy cache nếu cần.
- Không dùng khi không có quan hệ bộ phận - tổng thể thực sự, hoặc khi lá và composite cần interface rất khác nhau.

**Pattern liên quan:** Decorator (cấu trúc đệ quy tương tự nhưng chỉ một con và để thêm hành vi); Iterator/Visitor (duyệt cây, ở đây là `products()` và `switch` đầy đủ); Flyweight (có thể chia sẻ các nút lá).

## 7. Mã nguồn, test, cách chạy

- [`CatalogItem`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/CatalogItem.java)
- [`Product`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/Product.java), [`Bundle`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/Bundle.java)
- [`CompositeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/CompositeMain.java)
- [`ProductBundleCompositeTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/composite/ProductBundleCompositeTest.java)

```bash
./gradlew test --tests ProductBundleCompositeTest
```
