# Hash Table

## 1. Bài toán thực tế

- **Session store:** mỗi request web mang một session id phải được tra ra session trong O(1), trong khi người dùng đăng nhập/đăng xuất suốt ngày.
- **Đếm từ:** đếm mọi từ khác nhau trong một luồng văn bản chỉ với một lượt duyệt; số từ phân biệt không biết trước.
- **Chỉ mục SKU:** "còn bao nhiêu ABC-1234 trong kho?" giữa hàng trăm nghìn sản phẩm.

Cả ba đều là "tìm, lưu hoặc xóa theo khóa" và không cần thứ tự.

## 2. Cấu trúc và lý do phù hợp

`HashTableADT<K, V>` là hợp đồng dictionary chung. Hai họ cài đặt:

- `SeparateChainingHashTable` - mỗi bucket sở hữu một `DoublyLinkedList` các node.
- `OpenAddressingHashTable` - entry nằm trong hai mảng song song; xung đột được giải quyết bằng probing, điều khiển bởi `ProbingStrategy` và `CapacityPolicy`.

```mermaid
classDiagram
    class HashTableADT~K,V~ {
        <<interface>>
        insert(K, V) V
        get(K) V
        has(K) boolean
        remove(K) V
        merge(K, V, BinaryOperator) V
        keys() ArrayList
        values() ArrayList
    }
    class SeparateChainingHashTable
    class OpenAddressingHashTable
    class ProbingStrategy~K~ {
        <<interface>>
        offset(K, int, int) long
    }
    class CapacityPolicy {
        <<interface>>
        adjustCapacity(int) int
        initialCapacity(int) int
    }
    HashTableADT <|.. SeparateChainingHashTable
    HashTableADT <|.. OpenAddressingHashTable
    OpenAddressingHashTable --> ProbingStrategy
    OpenAddressingHashTable --> CapacityPolicy
    ProbingStrategy <|.. LinearProbe
    ProbingStrategy <|.. QuadraticProbe
    ProbingStrategy <|.. DoubleHashingProbingStrategy
    CapacityPolicy <|.. LinearProbingCapacityPolicy
    CapacityPolicy <|.. PowerOfTwoCapacityPolicy
    CapacityPolicy <|.. PrimeCapacityPolicy
```

Hợp đồng: khóa không được `null` (`NullPointerException`), cần `equals`/`hashCode` nhất quán và không được sửa khi đang lưu. Giá trị có thể `null`, nên dùng `has(key)` để phân biệt "không tồn tại". Iterator là fail-fast.

## 3. Cách hoạt động

**Chỉ số:** `hashCodeToIndex` = `(hash & 0xFFFFFFFFL) % capacity` (không bao giờ âm).

**Separate chaining.** Mặc định: capacity 10, load factor 0.5. `insert` tìm node đã có (cập nhật giá trị) hoặc thêm vào cuối danh sách của bucket. Khi `size > capacity * loadFactor`, capacity nhân đôi và mọi node được phân phối lại (amortized O(1)); xóa không bao giờ làm bảng co lại. Load factor lớn hơn 1 vẫn hợp lệ.

**Open addressing.** Lần thử `i` ghé ô `(home + probe.offset(key, i, capacity)) mod capacity`:

| Chiến lược (factory) | offset | Capacity policy | Lý do |
|---|---|---|---|
| `createLinear(step)` | `i * step` | `LinearProbingCapacityPolicy`: giữ `gcd(capacity, step) == 1` | thân thiện cache, nhưng bị primary clustering |
| `createQuadratic()` | `(i^2 + i) / 2` (số tam giác) | `PowerOfTwoCapacityPolicy` | thăm mọi ô khi kích thước là lũy thừa của 2 |
| `createDoubleHashing()` | `i * step(key)`, hash thứ hai ép nguyên tố cùng nhau với capacity | `PrimeCapacityPolicy` | khóa khác nhau có dãy thử khác nhau, không bị clustering |

```java
HashTableADT<String, Integer> t = OpenAddressingHashTableFactory
        .<String, Integer>createDoubleHashing().capacity(16).loadFactor(0.5f).build();
t.merge("apple", 1, Integer::sum);   // thành ngữ bộ đếm
```

Các bất biến chính:

- **Tombstone:** `remove` đánh dấu ô bằng đối tượng `TOMBSTONE` riêng thay vì làm trống, để không cắt đứt dãy probe của khóa khác. `find` bỏ qua tombstone nhưng nhớ cái đầu tiên; `insert` tái sử dụng nó.
- **`used` so với `size`:** `used` đếm entry sống cộng tombstone và là giá trị được so với ngưỡng load. Một ô mới tinh làm `used` vượt `capacity * loadFactor` sẽ kích hoạt `rebuild`; tái dùng tombstone thì không.
- **Rebuild:** tăng capacity qua `capacityPolicy.adjustCapacity` khi ít nhất một nửa ngưỡng là entry sống; nếu không thì rehash giữ nguyên capacity chỉ để dọn tombstone, nhờ đó vòng insert/remove liên tục không làm bảng chậm dần mãi.
- Builder kiểm tra `loadFactor` trong (0, 1] và làm tròn capacity ban đầu lên kích thước hợp lệ với policy (mặc định 7, tối thiểu 2). Tăng quá 2^30 ném `IllegalStateException`.

## 4. Độ phức tạp

| Thao tác | Kỳ vọng | Xấu nhất |
|---|---|---|
| `insert`, `get`, `has`, `remove`, `merge` | O(1) (chaining: O(1 + load factor)) | O(n) (chaining, mọi khóa va chạm); O(capacity) (open addressing) |
| resize / rebuild | O(n) (amortized O(1) mỗi insert) | - |
| `keys`, `values`, duyệt | O(capacity + n) | - |
| `clear` | O(capacity) | - |

## 5. Ví dụ sử dụng

Package [`hashtable/usecase`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/); mỗi class chọn loại bảng hợp với tải của nó:

- [`SessionStore`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/SessionStore.java) - **double hashing**: insert/remove dồn dập và id trông giống nhau. `open` từ chối id bị trùng, `find` trả về `Optional<Session>`, `close` xóa, `closeAllFor(userId)` duyệt một snapshot của `values()` vì xóa khi đang duyệt sẽ fail-fast.
- [`WordFrequencyCounter`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/WordFrequencyCounter.java) - **separate chaining**: tập khóa không biết trước, tăng dần và không bao giờ xóa. `add` đưa về chữ thường và tách từ rồi `counts.merge(token, 1, Integer::sum)`; `countOf` dùng `getOrDefault`; `top(n)` sắp xếp theo count giảm dần rồi theo từ.
- [`SkuInventoryIndex`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/SkuInventoryIndex.java) - **quadratic probing**: các record `StockItem` nhỏ, bất biến nằm trong mảng phẳng; `discontinue` để lại tombstone mà lần insert sau tái sử dụng. `reserve` ném `InsufficientStockException`; `lowStock(threshold)` quét `values()` trong O(capacity). Khóa là record [`Sku`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/usecase/Sku.java) đã được kiểm tra định dạng (`ABC-1234`).

Mã nguồn chính: [`SeparateChainingHashTable.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/separatechaining/SeparateChainingHashTable.java), [`OpenAddressingHashTable.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/OpenAddressingHashTable.java), [`OpenAddressingHashTableFactory.java`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/OpenAddressingHashTableFactory.java), [`probing/`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/probing/), [`capacity/`](../../../app/src/main/java/io/github/arisnguyen/d2s/dsa/hashtable/openaddressing/capacity/).

## 6. Cạm bẫy / khi nào KHÔNG nên dùng

- Không có thứ tự: `keys()` theo thứ tự bucket/ô, không phải thứ tự thêm vào hay đã sắp xếp. Cần "gần nhất", "trong khoảng" hay "top N" thì dùng [binary search tree](binary-search-tree.md).
- Sửa khóa sau khi insert (hoặc `hashCode` kém) làm entry không tìm thấy được hoặc suy biến thành O(n).
- Ghép sai probing với capacity (ví dụ quadratic trên kích thước không phải lũy thừa của 2) có thể bỏ sót ô; hãy dùng các cặp có sẵn trong factory.
- Open addressing cần load factor dưới 1 và tombstone làm tăng tải; chaining tốn bộ nhớ hơn mỗi entry.
- Đừng sửa bảng khi đang duyệt; hãy lấy snapshot `keys()`/`values()` trước.
- Không thread-safe.

## 7. Chạy thử

```bash
./gradlew test --tests HashTableBehaviourTest
./gradlew test --tests SeparateChainingHashTableTest
./gradlew test --tests LinearProbingHashTableTest
./gradlew test --tests QuadraticProbingHashTableTest
./gradlew test --tests DoubleHashingHashTableTest
./gradlew test --tests HashTableUseCasesTest

# demo
./gradlew classes
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.hashtable.usecase.HashTableScenarioMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.hashtable.separatechaining.SeparateChainingHashTableMain
java -cp app/build/classes/java/main io.github.arisnguyen.d2s.dsa.hashtable.openaddressing.OpenAddressingHashTableMain
```
