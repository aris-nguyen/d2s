# Binary Search Tree

## 1. Bài toán thực tế

- **Danh mục sản phẩm:** "laptop từ 500 đến 900", "món tốt nhất trong tầm 300". Hash table tìm theo SKU được nhưng không trả lời được câu hỏi về giá, còn quét mọi sản phẩm cho mỗi truy vấn là O(n).
- **Bảng xếp hạng:** điểm đến liên tục, màn hình "top 10" được đọc nhiều hơn rất nhiều so với số lần thay đổi, và sắp xếp lại ở mỗi lần đọc là lãng phí.

Cả hai cần một tập luôn được sắp xếp, cập nhật rẻ và hỗ trợ truy vấn theo thứ tự.

## 2. Cấu trúc và lý do phù hợp

Cây con trái của mỗi node chứa phần tử nhỏ hơn, cây con phải chứa phần tử lớn hơn, nên duyệt in-order cho thứ tự tăng dần. Phần tử là duy nhất, không `null` và `Comparable`.

```mermaid
classDiagram
    class TreeADT~T~ {
        <<interface>>
        add(T) boolean
        remove(T) boolean
        contains(T) boolean
        floor(T) Optional
        ceiling(T) Optional
        lower(T) Optional
        higher(T) Optional
        range(T, T) ArrayList
        largest(int) ArrayList
        traverse(TreeTraversalOrder) Iterator
    }
    class BinarySearchTree~T~ {
        -Node root
        +findMin() T
        +findMax() T
    }
    class ProductCatalog {
        -TreeADT byPrice
        -HashTableADT bySku
    }
    class Leaderboard {
        -TreeADT ranking
        -HashTableADT bestByPlayer
    }
    TreeADT <|.. BinarySearchTree
    ProductCatalog o-- BinarySearchTree
    Leaderboard o-- BinarySearchTree
```

## 3. Cách hoạt động

- **Không tự cân bằng, không có phép xoay (rotation).** Chiều cao là O(log n) nếu thứ tự chèn đa dạng nhưng O(n) với dữ liệu đã sắp xếp (mọi node là con phải). Mọi thao tác tốn O(h).
- **Tất cả đều không đệ quy,** nên cây suy biến hàng triệu node cũng không làm tràn call stack. Các phép duyệt dùng `ArrayBasedStack` / `LinkedListQueue` của repo.
- **`add`** đi xuống và so sánh; phần tử bằng nhau trả về `false`. **`remove`** có ba trường hợp: node có 0 hoặc 1 con được thay bằng con đó qua `replaceChild`; node có hai con thì dữ liệu được ghi đè bằng successor in-order (node trái nhất của cây con phải), rồi successor bị gỡ ra.
- **Truy vấn láng giềng gần nhất** ghi nhớ ứng viên tốt nhất trong khi đi xuống:

```java
// floor: phần tử lớn nhất <= x
if (cmp == 0) return Optional.of(curr.data);
if (cmp < 0) curr = curr.left;
else { best = curr; curr = curr.right; }
```

`ceiling` là bản đối xứng; `lower` và `higher` là bản chặt (strict). Tất cả trả về `Optional`.
- **`range(from, to)`** (gồm cả hai đầu, tăng dần) là duyệt in-order bằng stack, bỏ qua cây con nằm hoàn toàn dưới `from` và dừng ở phần tử đầu tiên lớn hơn `to`, cho O(h + k). `from > to` ném `IllegalArgumentException`.
- **`largest(n)`** lấy n phần tử đầu của phép duyệt `REVERSE_IN_ORDER` (phải, node, trái): O(h + n). n âm sẽ ném lỗi.
- **Các kiểu duyệt:** `TreeTraversalOrder` gồm `PRE_ORDER`, `IN_ORDER` (mặc định cho `iterator()`), `REVERSE_IN_ORDER`, `POST_ORDER`, `LEVEL_ORDER`. Iterator là fail-fast qua `modificationCount`.

## 4. Độ phức tạp

h = chiều cao, k = kích thước kết quả.

| Thao tác | Chi phí |
|---|---|
| `add`, `remove`, `contains`, `floor`, `ceiling`, `lower`, `higher`, `findMin`, `findMax` | O(h) |
| `range(from, to)` | O(h + k) |
| `largest(n)` | O(h + n) |
| `height()`, duyệt toàn bộ, `toString` | O(n) |
| `size`, `isEmpty` | O(1) |

h xấp xỉ log n với thứ tự ngẫu nhiên, tới n với dữ liệu đã sắp xếp.

## 5. Ví dụ sử dụng

**Danh mục sản phẩm** - [`ProductCatalog.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/ProductCatalog.java) giữ một cây các [`PriceKey`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/PriceKey.java) (sắp theo giá, rồi theo SKU để các giá bằng nhau vẫn phân biệt được) cùng một hash table `bySku` để tra cứu và xóa theo id trong O(1).

- `searchByPrice(min, max)` gọi `range(PriceKey.lowestAt(min), PriceKey.highestAt(max))`. Các khóa sentinel (SKU rỗng đứng đầu, SKU `null` đứng cuối ở mức giá đó) biến "giá trong [min, max]" thành cận cây thông thường.
- `bestWithinBudget(b)` là `floor(highestAt(b))`; `cheapestAtLeast(p)` là `ceiling(lowestAt(p))`.
- `add` từ chối SKU trùng; `remove` cập nhật cả hai cấu trúc.

**Bảng xếp hạng** - [`Leaderboard.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/Leaderboard.java) sắp [`ScoreEntry`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/usecase/ScoreEntry.java) theo điểm (bằng điểm thì tên nhỏ hơn theo alphabet xếp hạng cao hơn), nên entry tốt nhất chính là phần tử lớn nhất của cây.

- `submit(player, score)` tra entry cũ của người chơi trong hash table; chỉ điểm tốt hơn hẳn mới xóa entry cũ và thêm entry mới.
- `top(n)` là `ranking.largest(n)`; `rankOf(player)` duyệt reverse in-order và đếm đến entry đó, O(rank).

Mã nguồn chính: [`BinarySearchTree.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/BinarySearchTree.java), [`TreeADT.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/tree/TreeADT.java). Các use case ghép cây với [hash table](hash-table.md): hash lo định danh, cây lo thứ tự.

## 6. Cạm bẫy / khi nào KHÔNG nên dùng

- **Không tự cân bằng:** chèn dữ liệu đã sắp xếp làm mọi thao tác thành O(n). Hãy xáo trộn khi nạp hàng loạt hoặc dùng cây cân bằng nếu thứ tự đầu vào có thể bất lợi.
- `compareTo` phải nhất quán với quan hệ bằng; hai phần tử so sánh bằng nhau bị coi là trùng và lần `add` thứ hai trả về `false`.
- Giá trị `null` bị từ chối bằng `NullPointerException`.
- Nếu chỉ cần tra cứu chính xác, [hash table](hash-table.md) nhanh và đơn giản hơn.
- Sửa cây khi đang duyệt ném `ConcurrentModificationException`; không thread-safe.

## 7. Chạy thử

```bash
./gradlew test --tests BinarySearchTreeTest
./gradlew test --tests BinarySearchTreeOrderedQueriesTest
./gradlew test --tests TreeUseCasesTest

# demo
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.tree.BinarySearchTreeMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.tree.usecase.TreeScenarioMain
```
