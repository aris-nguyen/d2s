# Singleton

## 1. Bài toán thực tế

Mọi thành phần trong một service đều đọc cùng một bộ cấu hình (`http.timeout.ms`, các feature toggle) và ghi vào cùng một audit trail. Nếu mỗi thành phần tự nạp một bản riêng, giá trị timeout đổi lúc chạy sẽ chỉ một số nơi nhìn thấy, còn audit log bị chia thành nhiều danh sách rời rạc, sai thứ tự. Ta cần đúng một instance dùng chung, an toàn đa luồng, cho mỗi JVM.

## 2. Ý định (Intent)

Đảm bảo một lớp chỉ có duy nhất một instance và cung cấp một điểm truy cập toàn cục tới nó.

## 3. Cấu trúc

Dự án minh họa ba cách viết Singleton phổ biến trong Java, mỗi cách có đánh đổi riêng.

```mermaid
classDiagram
    class ConfigRegistry {
        -Map~String,String~ values
        -ConfigRegistry()
        +getInstance() ConfigRegistry$
        +put(key, value)
        +find(key) Optional~String~
        +require(key) String
        +getInt(key, default) int
        +snapshot() Map
    }
    class Holder {
        <<nested, private>>
        -ConfigRegistry INSTANCE$
    }
    class FeatureFlags {
        <<enumeration>>
        INSTANCE
        +set(flag, enabled)
        +isEnabled(flag) boolean
    }
    class AuditLog {
        -AuditLog instance$ volatile
        -AuditLog()
        +getInstance() AuditLog$
        +record(entry)
        +entries() List~String~
    }
    ConfigRegistry --> Holder : khởi tạo lazy
```

| Biến thể | Lớp | Kỹ thuật |
|---|---|---|
| Initialization-on-demand holder | `ConfigRegistry` | Dựa vào đảm bảo khởi tạo lớp của JVM để lazy và an toàn |
| Enum singleton | `FeatureFlags` | Một hằng enum duy nhất, `INSTANCE` |
| Double-checked locking | `AuditLog` | Trường `volatile` kết hợp khối `synchronized` |

## 4. Phân tích cài đặt

**Holder idiom.** Constructor private chặn `new`; lớp lồng `Holder` chỉ được khởi tạo khi `getInstance()` chạm tới lần đầu, nên việc tạo lazy không cần khóa.

```java
public static ConfigRegistry getInstance() {
    return Holder.INSTANCE;
}
private static final class Holder {
    private static final ConfigRegistry INSTANCE = new ConfigRegistry();
}
```

Trạng thái nằm trong `ConcurrentHashMap` nên `put`/`find` an toàn với mọi luồng. `getInt` bọc số sai định dạng thành `IllegalStateException` có nêu tên key, còn `snapshot()` trả `Map.copyOf(values)` để bên ngoài không sửa được nội bộ.

**Enum.** `FeatureFlags` chỉ là `INSTANCE;` cộng một map đồng thời. JVM bảo đảm duy nhất một instance và chống được tấn công reflection lẫn serialization.

**Double-checked locking.** Dùng khi holder không phù hợp. `volatile` đảm bảo không luồng nào thấy đối tượng mới tạo dở:

```java
AuditLog local = instance;
if (local == null) {
    synchronized (AuditLog.class) {
        local = instance;
        if (local == null) { local = new AuditLog(); instance = local; }
    }
}
return local;
```

`entries()` trả `List.copyOf(...)` của một `CopyOnWriteArrayList`, tức là một bản nhìn bất biến và có thứ tự.

## 5. Ví dụ sử dụng (`SingletonMain`)

```mermaid
sequenceDiagram
    participant A as Component A
    participant B as Component B
    participant R as ConfigRegistry
    A->>R: getInstance().put("http.timeout.ms","2500")
    B->>R: getInstance()
    R-->>B: cùng một instance
    B->>R: getInt("http.timeout.ms", 1000)
    R-->>B: 2500
```

```java
ConfigRegistry.getInstance().put("http.timeout.ms", "2500");
ConfigRegistry other = ConfigRegistry.getInstance();
// other == ConfigRegistry.getInstance()  -> true
FeatureFlags.INSTANCE.set("new-checkout", true);
AuditLog.getInstance().record("config loaded");
```

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Singleton là trạng thái toàn cục có thể thay đổi. Các test dùng chung nó; code cung cấp `clear()` / `reset()` đúng để test dọn về trạng thái sạch (`SingletonTest.resetState`).
- Phụ thuộc bị ẩn: nơi gọi tự `getInstance()` thay vì khai báo thứ mình cần. Nên dùng constructor injection và chỉ gọi singleton ở composition root.
- Không dùng khi mỗi tenant, request hoặc test cần cấu hình riêng, hay khi audit trail cần được chia phân vùng hoặc lưu trữ độc lập.
- Enum singleton không thể kế thừa lớp hay nhận tham số constructor; double-checked locking dễ sai (quên `volatile`). Hãy ưu tiên holder hoặc enum.

**Pattern liên quan:** Abstract Factory và Builder thường được cài như singleton; Facade hay là singleton; Flyweight factory (`MarkerStyleFactory`) chia sẻ nhiều instance chứ không chỉ một.

## 7. Mã nguồn, test, cách chạy

- [`ConfigRegistry`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/ConfigRegistry.java)
- [`FeatureFlags`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/FeatureFlags.java)
- [`AuditLog`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/AuditLog.java)
- [`SingletonMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/SingletonMain.java)
- [`SingletonTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/singleton/SingletonTest.java) (có test đồng thời kiểm tra chỉ một instance khi nhiều luồng tranh chấp)

```bash
./gradlew test --tests SingletonTest
```
