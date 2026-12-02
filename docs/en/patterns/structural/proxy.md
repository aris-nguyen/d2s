# Proxy

## 1. Real-world problem

A video platform's catalogue lives in a remote service. Opening a connection is slow, so it should happen only when first needed (virtual proxy). Popular videos are fetched repeatedly, so results should be cached for a few minutes (caching proxy). Premium videos must not be served to free viewers (protection proxy). Mixing all of this into the remote client, or into every caller, makes both hard to test.

## 2. Intent

Provide a surrogate for another object to control access to it.

## 3. Structure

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
    LazyVideoServiceProxy ..> RemoteVideoService : creates on demand
    CachingVideoServiceProxy --> VideoService : delegate
    AccessControlVideoServiceProxy --> VideoService : delegate
```

## 4. Implementation walkthrough

All proxies implement `VideoService`, so clients cannot tell them from the real service.

**Virtual proxy.** `LazyVideoServiceProxy` receives a `Supplier` and builds the target on first call, using double-checked locking with a `volatile` field; a `null` from the supplier fails fast:

```java
local = Objects.requireNonNull(factory.get(), "factory returned null");
target = local;
```

**Caching proxy.** Entries expire after `ttl`; time comes from an injected `Clock`, so tests advance time deterministically. Failures from the delegate are not cached because `put` happens only after a successful call:

```java
Entry entry = cache.get(videoId);
if (entry != null && clock.instant().isBefore(entry.expiresAt())) { hits.increment(); return entry.video(); }
misses.increment();
Video video = delegate.getVideo(videoId);
cache.put(videoId, new Entry(video, clock.instant().plus(ttl)));
```

**Protection proxy.** Fetches the video and throws `AccessDeniedException` if it is premium and the `Viewer` is not.

## 5. Usage example (`ProxyMain`)

The demo stacks the proxies: access control, then cache, then lazy loading, then the remote service.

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
    L->>R: create (first use), getVideo("v1")
    R-->>C: Video v1
    C->>A: getVideo("v1")
    A->>K: getVideo("v1")
    K-->>A: cached [hit]
    C->>A: getVideo("v2")
    A-->>C: AccessDeniedException (premium)
```

Output: `Connected yet? false` before the first call, then `Cache hits=1 misses=1`, then `Denied: alice needs a premium subscription for v2`. Because access control is outermost, a cached premium video is never leaked to a free viewer; the `cacheDoesNotLeakPremiumContent` test pins this order.

## 6. Trade-offs, pitfalls, when NOT to use

- Cross-cutting access concerns are separated from the real service, and each proxy is tested in isolation.
- Extra indirection and latency; stacking order is semantic (put security outside caches).
- The cache is unbounded and expires lazily, so memory grows with distinct ids; add a size limit or eviction for production.
- Cached objects must be immutable (`Video` is a record).
- Do not use a proxy when plain calls suffice. If the goal is adding features rather than controlling access, Decorator is the better name for the intent, though the structure is the same.

**Related patterns:** Decorator (same structure, different intent; see the API client example), Adapter (changes the interface), Facade (simplifies many interfaces), Singleton (lazy initialisation with double-checked locking appears in both).

## 7. Source, tests, run

- [`VideoService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/VideoService.java), [`RemoteVideoService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/RemoteVideoService.java)
- [`LazyVideoServiceProxy`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/LazyVideoServiceProxy.java), [`CachingVideoServiceProxy`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/CachingVideoServiceProxy.java), [`AccessControlVideoServiceProxy`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/AccessControlVideoServiceProxy.java)
- [`ProxyMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/proxy/ProxyMain.java)
- [`VideoServiceProxyTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/proxy/VideoServiceProxyTest.java)

```bash
./gradlew test --tests VideoServiceProxyTest
```
