# Flyweight

## 1. Real-world problem

A map layer shows tens of thousands of points of interest: cafes, ATMs, pharmacies. Each marker has a position and a label, but also a heavy icon (a rasterised SVG with a colour and size). Only a handful of distinct icon looks exist, yet creating one icon per marker would waste memory and CPU on duplicates.

## 2. Intent

Use sharing to support large numbers of fine-grained objects efficiently by splitting state into shared (intrinsic) and per-object (extrinsic) parts.

## 3. Structure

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
    MarkerStyleFactory ..> MarkerStyle : creates / shares
    MarkerStyleFactory ..> Key
    Marker --> MarkerStyle : shared reference
    MapLayer --> MarkerStyleFactory
    MapLayer o-- Marker
```

Intrinsic state (shared, immutable): category, colour, size, icon. Extrinsic state (per marker): id, lat, lon, label.

## 4. Implementation walkthrough

The factory is a cache keyed by the small `MarkerStyle.Key` record. `computeIfAbsent` makes creation atomic, so concurrent callers always get the same instance:

```java
requests.increment();
return cache.computeIfAbsent(new MarkerStyle.Key(category, color, sizePx), MarkerStyleFactory::build);
```

`build` stands in for expensive work (loading and rasterising an icon, here a formatted SVG string). `MarkerStyle` is an immutable record validating colour with `#RRGGBB` and positive size; immutability is what makes sharing safe. `Marker` is a small record that holds a reference to its style plus the unique data, validating latitude (-90..90) and longitude (-180..180).

`MapLayer.add` never creates styles itself, it always asks the factory. `distinctStyleInstances()` counts unique styles with an `IdentityHashMap`, proving that sharing is by reference. `factory.reuseRatio()` reports `(requests - created) / requests`.

## 5. Usage example (`FlyweightMain`)

```mermaid
sequenceDiagram
    participant L as MapLayer
    participant F as MarkerStyleFactory
    participant S as MarkerStyle
    L->>F: styleFor("cafe", "#8B4513", 24)
    F->>S: build (first time only)
    F-->>L: style
    L->>F: styleFor("cafe", "#8B4513", 24)
    F-->>L: same instance
    L->>L: new Marker(id, lat, lon, label, style)
```

```java
for (int i = 0; i < 10_000; i++) {
    boolean cafe = i % 2 == 0;
    layer.add(10 + i * 0.0001, 106 + i * 0.0001, "POI " + i,
            cafe ? "cafe" : "atm", cafe ? "#8B4513" : "#1E90FF", 24);
}
```

Result: 10,000 markers, 2 style instances, reuse ratio 0.9998.

## 6. Trade-offs, pitfalls, when NOT to use

- Large memory savings when many objects share few distinct states.
- Flyweights must be immutable; mutating a shared style would change every marker using it.
- The factory cache grows with the number of distinct keys and never evicts, so avoid unbounded key spaces (for example a free-form colour per marker).
- Separating state adds indirection and complexity; measure first. Do not use it if objects are few, mostly unique, or cheap.
- Identity comparison of flyweights is valid only when all creation goes through the factory.

**Related patterns:** Factory/Singleton (the factory is typically a single shared instance per layer or application); Composite (leaves are often flyweights); Prototype (alternative way to avoid repeated construction).

## 7. Source, tests, run

- [`MarkerStyleFactory`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MarkerStyleFactory.java)
- [`MarkerStyle`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MarkerStyle.java), [`Marker`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/Marker.java), [`MapLayer`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MapLayer.java)
- [`FlyweightMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/FlyweightMain.java)
- [`MarkerFlyweightTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/flyweight/MarkerFlyweightTest.java) (includes a thread-safety test)

```bash
./gradlew test --tests MarkerFlyweightTest
```
