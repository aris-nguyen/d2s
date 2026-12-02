# Flyweight

## 1. Bài toán thực tế

Một lớp bản đồ hiển thị hàng chục nghìn điểm quan tâm: quán cà phê, cây ATM, nhà thuốc. Mỗi marker có vị trí và nhãn, nhưng cũng có một icon nặng (SVG đã rasterize với màu và kích thước). Chỉ có vài kiểu icon khác nhau, vậy mà tạo một icon cho mỗi marker sẽ phí bộ nhớ và CPU cho các bản trùng lặp.

## 2. Ý định (Intent)

Dùng chia sẻ để hỗ trợ hiệu quả số lượng lớn đối tượng nhỏ, bằng cách tách trạng thái thành phần dùng chung (intrinsic) và phần riêng của từng đối tượng (extrinsic).

## 3. Cấu trúc

```mermaid
classDiagram
    class MarkerStyleFactory {
        <<FlyweightFactory>>
        -Map~Key,MarkerStyle~ cache
        +styleFor(category, color, sizePx) MarkerStyle
        +createdCount() int
        +requestCount() long
        +reuseRatio() double
    }
    class MarkerStyle {
        <<record, Flyweight, intrinsic>>
        category, color, sizePx, iconSvg
    }
    class Key {
        <<MarkerStyle.Key record>>
        category, color, sizePx
    }
    class Marker {
        <<record, extrinsic context>>
        id, lat, lon, label, style
    }
    class MapLayer {
        <<client>>
        +add(lat, lon, label, category, color, sizePx) Marker
        +inBounds(...) List~Marker~
        +distinctStyleInstances() int
    }
    MarkerStyleFactory ..> MarkerStyle : tạo / chia sẻ
    MarkerStyleFactory ..> Key
    Marker --> MarkerStyle : tham chiếu dùng chung
    MapLayer --> MarkerStyleFactory
    MapLayer o-- Marker
```

Trạng thái intrinsic (dùng chung, bất biến): category, màu, kích thước, icon. Trạng thái extrinsic (riêng từng marker): id, lat, lon, label.

## 4. Phân tích cài đặt

Factory là một cache khóa theo record nhỏ `MarkerStyle.Key`. `computeIfAbsent` làm việc tạo trở nên nguyên tử, nên các luồng đồng thời luôn nhận cùng một instance:

```java
requests.increment();
return cache.computeIfAbsent(new MarkerStyle.Key(category, color, sizePx), MarkerStyleFactory::build);
```

`build` đại diện cho công việc tốn kém (nạp và rasterize icon, ở đây là một chuỗi SVG được format). `MarkerStyle` là record bất biến, kiểm tra màu theo `#RRGGBB` và kích thước dương; tính bất biến chính là điều làm cho việc chia sẻ an toàn. `Marker` là record nhỏ giữ tham chiếu tới style cùng dữ liệu riêng, kiểm tra vĩ độ (-90..90) và kinh độ (-180..180).

`MapLayer.add` không bao giờ tự tạo style mà luôn hỏi factory. `distinctStyleInstances()` đếm style duy nhất bằng `IdentityHashMap`, chứng minh việc chia sẻ là theo tham chiếu. `factory.reuseRatio()` báo `(requests - created) / requests`.

## 5. Ví dụ sử dụng (`FlyweightMain`)

```mermaid
sequenceDiagram
    participant L as MapLayer
    participant F as MarkerStyleFactory
    participant S as MarkerStyle
    L->>F: styleFor("cafe", "#8B4513", 24)
    F->>S: build (chỉ lần đầu)
    F-->>L: style
    L->>F: styleFor("cafe", "#8B4513", 24)
    F-->>L: cùng instance
    L->>L: new Marker(id, lat, lon, label, style)
```

```java
for (int i = 0; i < 10_000; i++) {
    boolean cafe = i % 2 == 0;
    layer.add(10 + i * 0.0001, 106 + i * 0.0001, "POI " + i,
            cafe ? "cafe" : "atm", cafe ? "#8B4513" : "#1E90FF", 24);
}
```

Kết quả: 10.000 marker, 2 instance style, reuse ratio 0.9998.

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Tiết kiệm bộ nhớ lớn khi nhiều đối tượng cùng chia sẻ ít trạng thái khác nhau.
- Flyweight phải bất biến; sửa một style dùng chung sẽ đổi mọi marker đang dùng nó.
- Cache của factory tăng theo số khóa khác nhau và không bao giờ loại bỏ, nên tránh không gian khóa không giới hạn (ví dụ màu tự do cho từng marker).
- Tách trạng thái làm tăng tầng gián tiếp và độ phức tạp; hãy đo trước. Không dùng khi đối tượng ít, hầu như độc nhất, hoặc rẻ.
- So sánh danh tính flyweight chỉ hợp lệ khi mọi việc tạo đều đi qua factory.

**Pattern liên quan:** Factory/Singleton (factory thường là một instance dùng chung cho mỗi layer hoặc ứng dụng); Composite (các lá thường là flyweight); Prototype (cách khác để tránh dựng lặp).

## 7. Mã nguồn, test, cách chạy

- [`MarkerStyleFactory`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MarkerStyleFactory.java)
- [`MarkerStyle`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MarkerStyle.java), [`Marker`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/Marker.java), [`MapLayer`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MapLayer.java)
- [`FlyweightMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/FlyweightMain.java)
- [`MarkerFlyweightTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MarkerFlyweightTest.java) (có test an toàn đa luồng)

```bash
./gradlew test --tests MarkerFlyweightTest
```
