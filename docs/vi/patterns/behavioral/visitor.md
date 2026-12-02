# Visitor

## 1. Bài toán thực tế

Giỏ hàng chứa sách, đồ điện tử và thực phẩm. Luật thuế và vận chuyển khác nhau theo loại (sách thuế 5%, điện tử 15%, thực phẩm 0%; phí ship theo đơn vị cũng khác), và các tính năng khác cần thao tác riêng theo loại như in nhãn. Nhét mọi thao tác vào từng class sản phẩm làm domain model phình to; chuỗi `instanceof` trong service dễ bị thiếu khi có loại sản phẩm mới.

## 2. Ý định (Intent)

Biểu diễn một thao tác thực hiện trên các phần tử của một cấu trúc đối tượng thành một đối tượng riêng, để thêm thao tác mới mà không sửa các class phần tử.

## 3. Cấu trúc

```mermaid
classDiagram
    class CartItem {
        <<sealed interface>>
        +name() String
        +unitPrice() BigDecimal
        +quantity() int
        +accept(CartItemVisitor~R~) R
        +lineTotal() BigDecimal
    }
    class Book
    class Electronic
    class Food
    class CartItemVisitor~R~ {
        <<interface>>
        +visitBook(Book) R
        +visitElectronic(Electronic) R
        +visitFood(Food) R
    }
    class TaxAndShippingCalculatorVisitor {
        +chargesFor(Collection) ItemCharges
    }
    class ItemLabelVisitor
    class ItemCharges {
        <<record>>
        tax, shipping
    }
    CartItem <|.. Book
    CartItem <|.. Electronic
    CartItem <|.. Food
    CartItemVisitor <|.. TaxAndShippingCalculatorVisitor
    CartItemVisitor <|.. ItemLabelVisitor
    CartItem ..> CartItemVisitor : accept
    TaxAndShippingCalculatorVisitor ..> ItemCharges
```

| Vai trò GoF | Class |
|---|---|
| Element | `CartItem` (sealed) |
| ConcreteElement | `CartItem.Book`, `CartItem.Electronic`, `CartItem.Food` (record) |
| Visitor | `CartItemVisitor<R>` |
| ConcreteVisitor | `TaxAndShippingCalculatorVisitor` (`R = ItemCharges`), `ItemLabelVisitor` (`R = String`) |
| Object structure | mọi `Collection<? extends CartItem>` (demo dùng `List`) |

```mermaid
sequenceDiagram
    participant C as Client
    participant B as Book
    participant V as TaxAndShippingCalculatorVisitor
    C->>B: accept(visitor)
    B->>V: visitBook(this)
    V-->>B: ItemCharges(tax, shipping)
    B-->>C: ItemCharges
```

## 4. Phân tích cài đặt

Double dispatch: `accept` được cài trong từng record cụ thể và gọi phương thức visit đúng kiểu của nó, nên overload chính xác được chọn mà không cần `instanceof`:

```java
record Book(String name, BigDecimal unitPrice, int quantity) implements CartItem {
    public <R> R accept(CartItemVisitor<R> visitor) { return visitor.visitBook(this); }
}
```

Visitor là generic theo kết quả, `CartItemVisitor<R>`, nên khác với `void visit` trong sách giáo khoa, một interface phục vụ được các đầu ra rất khác nhau. `TaxAndShippingCalculatorVisitor` trả `ItemCharges`; `ItemLabelVisitor` trả `String`. Không visitor nào thay đổi chính nó nên đều không có trạng thái và tái sử dụng được.

Phí được tính bằng một hàm hỗ trợ chung: thuế là `lineTotal * rate` làm tròn `HALF_UP` 2 chữ số, phí ship là đơn giá theo đơn vị nhân số lượng:

```java
private static ItemCharges charges(CartItem item, BigDecimal taxRate, BigDecimal shippingPerUnit) {
    BigDecimal tax = item.lineTotal().multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    BigDecimal shipping = shippingPerUnit.multiply(BigDecimal.valueOf(item.quantity()));
    return new ItemCharges(tax, shipping);
}
```

`chargesFor(items)` gộp kết quả từng món bằng `ItemCharges.plus`, bắt đầu từ `ItemCharges.ZERO`. Vì `CartItem` là sealed và interface visitor có một phương thức cho mỗi kiểu được phép, thêm loại sản phẩm mới sẽ làm mọi visitor lỗi biên dịch cho đến khi được xử lý.

## 5. Ví dụ sử dụng

Từ `VisitorMain`:

```java
List<CartItem> cart = List.of(
        new CartItem.Book("Clean Code", new BigDecimal("40.00"), 1),
        new CartItem.Electronic("Mechanical Keyboard", new BigDecimal("120.00"), 1),
        new CartItem.Food("Organic Coffee Beans", new BigDecimal("25.00"), 2));

cart.forEach(item -> System.out.println(item.accept(new ItemLabelVisitor())));
ItemCharges charges = new TaxAndShippingCalculatorVisitor().chargesFor(cart);
// thuế 2.00 + 18.00 + 0.00 = 20.00, ship 2.00 + 10.00 + 10.00 = 22.00
```

## 6. Đánh đổi, cạm bẫy

- Thêm thao tác mới rẻ (một visitor mới); thêm loại phần tử mới đắt (mọi visitor phải đổi). Chỉ dùng khi phân cấp phần tử ổn định, như một tập sealed đóng.
- Phần tử phải lộ đủ dữ liệu (`name`, `unitPrice`, `quantity`) cho visitor, làm yếu đóng gói đôi chút.
- Thay thế trong Java 21: `switch` với record pattern trên sealed interface cho kiểm tra đầy đủ mà không cần boilerplate `accept`/`visit`. Visitor vẫn hữu ích khi thao tác cần là đối tượng cắm được hoặc phân cấp không sealed.
- KHÔNG dùng khi các loại phần tử đổi thường xuyên, hoặc chỉ có một thao tác (một phương thức trên phần tử đơn giản hơn).
- Liên quan: Composite (visitor thường duyệt composite), Interpreter (thao tác trên cây biểu thức), Iterator (duyệt), Strategy.

## 7. Mã nguồn và test

- Mã nguồn: [`visitor/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/)
- Demo: [`VisitorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/VisitorMain.java)
- Test: [`VisitorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/VisitorTest.java)

```bash
./gradlew test --tests VisitorTest
```
