# Singleton

## 1. Real-world problem

Every part of a service reads the same settings (`http.timeout.ms`, feature toggles) and writes to the same audit trail. If each component loaded its own copy, a timeout changed at runtime would be seen by some callers and not by others, and audit entries would end up in separate, unordered lists. You need exactly one shared, thread-safe instance per JVM.

## 2. Intent

Ensure a class has exactly one instance and provide a global access point to it.

## 3. Structure

The project shows three idiomatic Java variants, each with a different trade-off.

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
    ConfigRegistry --> Holder : lazy creation
```

| Variant | Class | Technique |
|---|---|---|
| Initialization-on-demand holder | `ConfigRegistry` | JVM class-init guarantees laziness and safety |
| Enum singleton | `FeatureFlags` | One enum constant, `INSTANCE` |
| Double-checked locking | `AuditLog` | `volatile` field plus `synchronized` block |

## 4. Implementation walkthrough

**Holder idiom.** The private constructor blocks `new`; the nested `Holder` class is only initialised when `getInstance()` first touches it, so creation is lazy without any locking.

```java
public static ConfigRegistry getInstance() {
    return Holder.INSTANCE;
}
private static final class Holder {
    private static final ConfigRegistry INSTANCE = new ConfigRegistry();
}
```

State lives in a `ConcurrentHashMap`, so `put`/`find` are safe from any thread. `getInt` wraps a bad number in an `IllegalStateException` naming the key, and `snapshot()` returns `Map.copyOf(values)` so callers cannot mutate internals.

**Enum.** `FeatureFlags` is just `INSTANCE;` plus a concurrent map. The JVM guarantees one instance and protects against reflection and serialization attacks.

**Double-checked locking.** Used when a holder is not suitable. `volatile` ensures no thread sees a half-built object:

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

`entries()` returns `List.copyOf(...)` of a `CopyOnWriteArrayList`, giving an immutable, ordered view.

## 5. Usage example (`SingletonMain`)

```mermaid
sequenceDiagram
    participant A as Component A
    participant B as Component B
    participant R as ConfigRegistry
    A->>R: getInstance().put("http.timeout.ms","2500")
    B->>R: getInstance()
    R-->>B: same instance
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

## 6. Trade-offs, pitfalls, when NOT to use

- A singleton is global mutable state. Tests share it; the code exposes `clear()` / `reset()` precisely so tests can restore a clean state (`SingletonTest.resetState`).
- Hidden dependencies: callers reach for `getInstance()` instead of declaring what they need. Prefer constructor injection and call the singleton only at the composition root.
- Do not use it when each tenant, request or test needs its own configuration, or when the audit trail must be partitioned or persisted independently.
- Enum singletons cannot extend a class or take constructor arguments; double-checked locking is easy to get wrong (forgetting `volatile`). Choose holder or enum first.

**Related patterns:** Abstract Factory and Builder implementations are often singletons; Facade objects are commonly singletons; Flyweight factories (`MarkerStyleFactory`) share instances but many, not one.

## 7. Source, tests, run

- [`ConfigRegistry`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/ConfigRegistry.java)
- [`FeatureFlags`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/FeatureFlags.java)
- [`AuditLog`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/AuditLog.java)
- [`SingletonMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/singleton/SingletonMain.java)
- [`SingletonTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/singleton/SingletonTest.java) (includes concurrency tests for single instance under contention)

```bash
./gradlew test --tests SingletonTest
```
