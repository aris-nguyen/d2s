# Visitor

## 1. Real-world problem

A shopping cart holds books, electronics and food. Tax and shipping rules differ per type (books 5% tax, electronics 15%, food 0%; shipping per unit differs too), and other features need other per-type operations such as printing labels. Putting every operation inside each item class bloats the domain model; an `instanceof` chain in a service is easy to leave incomplete when a new item type appears.

## 2. Intent

Represent an operation to be performed on the elements of an object structure as a separate object, so new operations can be added without changing the element classes.

## 3. Structure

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

| GoF role | Class |
|---|---|
| Element | `CartItem` (sealed) |
| ConcreteElement | `CartItem.Book`, `CartItem.Electronic`, `CartItem.Food` (records) |
| Visitor | `CartItemVisitor<R>` |
| ConcreteVisitor | `TaxAndShippingCalculatorVisitor` (`R = ItemCharges`), `ItemLabelVisitor` (`R = String`) |
| Object structure | any `Collection<? extends CartItem>` (a `List` in the demo) |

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

## 4. Implementation walkthrough

Double dispatch: `accept` is implemented in each concrete record and calls the visit method for its own type, so the right overload is chosen without `instanceof`:

```java
record Book(String name, BigDecimal unitPrice, int quantity) implements CartItem {
    public <R> R accept(CartItemVisitor<R> visitor) { return visitor.visitBook(this); }
}
```

The visitor is generic in its result, `CartItemVisitor<R>`, so unlike the textbook `void visit`, one interface serves very different outputs. `TaxAndShippingCalculatorVisitor` returns `ItemCharges`; `ItemLabelVisitor` returns a `String`. Neither mutates the visitor, so both are stateless and reusable.

Charges are computed by a shared helper: tax is `lineTotal * rate` rounded `HALF_UP` to 2 places, shipping is a per-unit rate times quantity:

```java
private static ItemCharges charges(CartItem item, BigDecimal taxRate, BigDecimal shippingPerUnit) {
    BigDecimal tax = item.lineTotal().multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    BigDecimal shipping = shippingPerUnit.multiply(BigDecimal.valueOf(item.quantity()));
    return new ItemCharges(tax, shipping);
}
```

`chargesFor(items)` folds the per-item results with `ItemCharges.plus`, starting at `ItemCharges.ZERO`. Because `CartItem` is sealed and the visitor interface has one method per permitted type, adding a new item type breaks compilation of every visitor until it is handled.

## 5. Usage example

From `VisitorMain`:

```java
List<CartItem> cart = List.of(
        new CartItem.Book("Clean Code", new BigDecimal("40.00"), 1),
        new CartItem.Electronic("Mechanical Keyboard", new BigDecimal("120.00"), 1),
        new CartItem.Food("Organic Coffee Beans", new BigDecimal("25.00"), 2));

cart.forEach(item -> System.out.println(item.accept(new ItemLabelVisitor())));
ItemCharges charges = new TaxAndShippingCalculatorVisitor().chargesFor(cart);
// tax 2.00 + 18.00 + 0.00 = 20.00, shipping 2.00 + 10.00 + 10.00 = 22.00
```

## 6. Trade-offs and pitfalls

- Adding a new operation is cheap (a new visitor); adding a new element type is expensive (every visitor changes). Use it only when the element hierarchy is stable, as with a closed sealed set.
- Elements must expose enough data (`name`, `unitPrice`, `quantity`) for visitors to work, which weakens encapsulation slightly.
- Java 21 alternative: a `switch` with record patterns over the sealed interface gives exhaustiveness checking without `accept`/`visit` boilerplate. Visitor remains useful when operations must be pluggable objects or the hierarchy is not sealed.
- Do NOT use it when element types change often, or when there is only one operation (a method on the element is simpler).
- Related: Composite (visitors commonly traverse composites), Interpreter (operating on expression trees), Iterator (traversal), Strategy.

## 7. Source and tests

- Source: [`visitor/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/)
- Demo: [`VisitorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/VisitorMain.java)
- Test: [`VisitorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/visitor/VisitorTest.java)

```bash
./gradlew test --tests VisitorTest
```
