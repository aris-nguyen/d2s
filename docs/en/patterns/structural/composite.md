# Composite

## 1. Real-world problem

An online shop sells single products and bundles ("Work-from-home kit"), and bundles can contain other bundles ("Cable pack") with their own discounts. The cart, the invoice and the catalog page all need the price and a printable breakdown. Code that checks "is this a product or a bundle?" at every call site, and recurses by hand, quickly becomes brittle.

## 2. Intent

Compose objects into tree structures and let clients treat individual objects and compositions uniformly.

## 3. Structure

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
    Bundle o-- CatalogItem : children
```

`CatalogItem permits Product, Bundle`, so the hierarchy is closed and `switch` over it can be exhaustive.

## 4. Implementation walkthrough

Both node kinds implement the same operations; the leaf answers directly and the composite combines its children's answers.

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

Because a child's `price()` already includes its own discount, nesting works to any depth. `render(sb, depth)` indents by depth and `describe()` provides the printable tree. Immutability is enforced: `Bundle` copies its children with `List.copyOf` (rejecting `null` elements), requires at least one item and a discount within 0..100; `Product` rounds its price to 2 decimals and rejects negatives. There is no `add`/`remove` on the component interface, so clients cannot mutate a tree they received.

## 5. Usage example (`CompositeMain`)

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
kit.describe();   // indented tree
kit.price();      // 1539.00
```

## 6. Trade-offs, pitfalls, when NOT to use

- Clients stay free of type checks and recursion; new composite behaviour (`price`, `products`) is added in one place per node type.
- The design puts only shared operations on the interface (the "safe" variant), so the leaf does not carry meaningless `add`/`remove` methods.
- Pitfall: cycles. Since bundles are immutable and built bottom-up, a bundle cannot contain itself; with mutable trees you must guard against this.
- Operations on huge trees recompute prices each call; cache if needed.
- Do not use it when there is no real part-whole hierarchy, or when leaves and composites need very different interfaces.

**Related patterns:** Decorator (similar recursive structure, but one child and adds behaviour); Iterator/Visitor (traversal, here `products()` and an exhaustive `switch`); Flyweight (can share leaf nodes).

## 7. Source, tests, run

- [`CatalogItem`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/CatalogItem.java)
- [`Product`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/Product.java), [`Bundle`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/Bundle.java)
- [`CompositeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/composite/CompositeMain.java)
- [`ProductBundleCompositeTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/composite/ProductBundleCompositeTest.java)

```bash
./gradlew test --tests ProductBundleCompositeTest
```
