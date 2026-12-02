# Proxy

## 1. Bài toán thực tế

Danh mục video của một nền tảng nằm ở một dịch vụ từ xa. Mở kết nối rất chậm nên chỉ nên làm khi cần lần đầu (virtual proxy). Các video phổ biến được lấy đi lấy lại nên kết quả cần được cache vài phút (caching proxy). Video premium không được phục vụ cho người xem miễn phí (protection proxy). Trộn tất cả vào client từ xa, hay vào mọi nơi gọi, khiến cả hai khó test.

## 2. Ý định (Intent)

Cung cấp một đại diện thay thế cho đối tượng khác để kiểm soát việc truy cập vào nó.

## 3. Cấu trúc

```mermaid
classDiagram
    class VideoService {
        <<interface, Subject>>
        +getVideo(videoId) Video
    }
    class RemoteVideoService {
        <<RealSubject>>
    }
    class LazyVideoServiceProxy {
        <<virtual proxy>>
        -Supplier factory
        -VideoService target
        +isInitialized() boolean
    }
    class CachingVideoServiceProxy {
        <<caching proxy>>
        -Duration ttl
        -Clock clock
        +hits() long
        +misses() long
    }
    class AccessControlVideoServiceProxy {
        <<protection proxy>>
        -Viewer viewer
    }
    VideoService <|.. RemoteVideoService
    VideoService <|.. LazyVideoServiceProxy
    VideoService <|.. CachingVideoServiceProxy
    VideoService <|.. AccessControlVideoServiceProxy
    LazyVideoServiceProxy ..> RemoteVideoService : tạo khi cần
    CachingVideoServiceProxy --> VideoService : delegate
    AccessControlVideoServiceProxy --> VideoService : delegate
```

## 4. Phân tích cài đặt

Mọi proxy đều cài `VideoService`, nên client không phân biệt được chúng với dịch vụ thật.

**Virtual proxy.** `LazyVideoServiceProxy` nhận một `Supplier` và dựng đối tượng đích ở lần gọi đầu, dùng double-checked locking với trường `volatile`; supplier trả `null` sẽ lỗi ngay:

```java
local = Objects.requireNonNull(factory.get(), "factory returned null");
target = local;
```

**Caching proxy.** Mục cache hết hạn sau `ttl`; thời gian lấy từ `Clock` được tiêm vào, nên test chủ động tua thời gian một cách xác định. Lỗi từ delegate không bị cache vì `put` chỉ chạy sau khi gọi thành công:

```java
Entry entry = cache.get(videoId);
if (entry != null && clock.instant().isBefore(entry.expiresAt())) { hits.increment(); return entry.video(); }
misses.increment();
Video video = delegate.getVideo(videoId);
cache.put(videoId, new Entry(video, clock.instant().plus(ttl)));
```

**Protection proxy.** Lấy video rồi ném `AccessDeniedException` nếu nó là premium mà `Viewer` thì không.

## 5. Ví dụ sử dụng (`ProxyMain`)

Demo xếp chồng các proxy: kiểm soát truy cập, rồi cache, rồi lazy loading, rồi dịch vụ từ xa.

```mermaid
sequenceDiagram
    participant C as Client
    participant A as AccessControl (alice, free)
    participant K as Caching
    participant L as Lazy
    participant R as RemoteVideoService
    C->>A: getVideo("v1")
    A->>K: getVideo("v1")
    K->>L: getVideo("v1") [miss]
    L->>R: tạo (lần đầu dùng), getVideo("v1")
    R-->>C: Video v1
    C->>A: getVideo("v1")
    A->>K: getVideo("v1")
    K-->>A: từ cache [hit]
    C->>A: getVideo("v2")
    A-->>C: AccessDeniedException (premium)
```

Đầu ra: `Connected yet? false` trước lần gọi đầu, sau đó `Cache hits=1 misses=1`, rồi `Denied: alice needs a premium subscription for v2`. Vì kiểm soát truy cập nằm ngoài cùng nên video premium trong cache không bao giờ lọt tới người xem miễn phí; test `cacheDoesNotLeakPremiumContent` khóa thứ tự này.

## 6. Đánh đổi, cạm bẫy, khi nào KHÔNG nên dùng

- Các mối quan tâm xuyên suốt về truy cập được tách khỏi dịch vụ thật, và từng proxy test riêng được.
- Thêm tầng gián tiếp và độ trễ; thứ tự xếp chồng có ý nghĩa (đặt bảo mật bên ngoài cache).
- Cache không giới hạn kích thước và hết hạn kiểu lazy, nên bộ nhớ tăng theo số id khác nhau; môi trường thật cần giới hạn kích thước hoặc eviction.
- Đối tượng được cache phải bất biến (`Video` là record).
- Không dùng proxy khi gọi trực tiếp là đủ. Nếu mục tiêu là thêm tính năng chứ không phải kiểm soát truy cập thì Decorator mới đúng ý định, dù cấu trúc giống nhau.

**Pattern liên quan:** Decorator (cùng cấu trúc, khác ý định; xem ví dụ API client), Adapter (đổi interface), Facade (đơn giản hóa nhiều interface), Singleton (khởi tạo lazy bằng double-checked locking xuất hiện ở cả hai).

## 7. Mã nguồn, test, cách chạy

- [`VideoService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/VideoService.java), [`RemoteVideoService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/RemoteVideoService.java)
- [`LazyVideoServiceProxy`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/LazyVideoServiceProxy.java), [`CachingVideoServiceProxy`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/CachingVideoServiceProxy.java), [`AccessControlVideoServiceProxy`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/AccessControlVideoServiceProxy.java)
- [`ProxyMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/ProxyMain.java)
- [`VideoServiceProxyTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/proxy/VideoServiceProxyTest.java)

```bash
./gradlew test --tests VideoServiceProxyTest
```
