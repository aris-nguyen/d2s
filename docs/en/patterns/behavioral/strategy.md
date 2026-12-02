# Strategy

## 1. Real-world problem

Checkout supports several payment methods (credit card, PayPal) and several shipping policies (standard with free shipping over a threshold, express). A `switch` on the method name inside the checkout code grows with every new option and mixes validation rules of unrelated providers.

## 2. Intent

Define a family of interchangeable algorithms, encapsulate each one, and let the client pick which to use at runtime.

## 3. Structure

```mermaid
classDiagram
    class CheckoutService {
        +checkout(Request) Result
    }
    class StrategyRegistry~S~ {
        +require(String) S
        +keys() Set
    }
    class PaymentStrategy {
        <<interface>>
        +key() String
        +pay(BigDecimal, String) PaymentReceipt
    }
    class CreditCardPayment
    class PayPalPayment
    class ShippingFeeStrategy {
        <<functional interface>>
        +fee(Parcel) BigDecimal
        +weightBased(base, perKg)$ ShippingFeeStrategy
        +freeOver(threshold, otherwise)$ ShippingFeeStrategy
    }
    class UnknownStrategyException
    PaymentStrategy <|.. CreditCardPayment
    PaymentStrategy <|.. PayPalPayment
    CheckoutService o-- StrategyRegistry : payments
    CheckoutService o-- StrategyRegistry : shipping
    StrategyRegistry o-- PaymentStrategy
    StrategyRegistry o-- ShippingFeeStrategy
    StrategyRegistry ..> UnknownStrategyException
```

| GoF role | Class |
|---|---|
| Strategy | `PaymentStrategy`, `ShippingFeeStrategy` |
| ConcreteStrategy | `CreditCardPayment`, `PayPalPayment`, and the lambdas from `weightBased` / `freeOver` |
| Context | `CheckoutService` |
| Strategy lookup | `StrategyRegistry<S>` |

## 4. Implementation walkthrough

Two styles of strategy are shown side by side. `PaymentStrategy` is a classic interface with named implementations that validate their own account format:

```java
// CreditCardPayment
String digits = account.replaceAll("[\\s-]", "");
if (!digits.matches("\\d{12,19}")) throw new IllegalArgumentException("card number must contain 12-19 digits");
return new PaymentReceipt(KEY, amount, "Paid " + amount + " using Credit Card ****" + last4);
```

Only the last four digits end up in the receipt. `ShippingFeeStrategy` is a `@FunctionalInterface` with static factories that return composable lambdas; `freeOver` wraps another strategy:

```java
static ShippingFeeStrategy freeOver(BigDecimal threshold, ShippingFeeStrategy otherwise) {
    return parcel -> parcel.subtotal().compareTo(threshold) >= 0 ? BigDecimal.ZERO : otherwise.fee(parcel);
}
```

`StrategyRegistry<S>` replaces the `switch`. It is built with a `Builder` (duplicate keys fail fast), stored as an unmodifiable sorted map, and `require(key)` throws `UnknownStrategyException` whose message lists the available keys.

`CheckoutService.checkout` is the context. It resolves both strategies by key, computes the fee (scaled to 2 decimals, `HALF_UP`), adds it to the subtotal and calls `payment.pay(total, account)`. Adding a payment method means adding a class and one `register` call; `CheckoutService` does not change.

## 5. Usage example

From `StrategyMain`:

```java
CheckoutService service = new CheckoutService(paymentRegistry(), shippingRegistry());

service.checkout(new CheckoutService.Request(
        new BigDecimal("250.00"), new BigDecimal("2"),
        "credit-card", "1234-5678-9012-3456", "standard"));   // shipping 0.00 (free over 100)

service.checkout(new CheckoutService.Request(
        new BigDecimal("40.00"), new BigDecimal("2"),
        "paypal", "user@example.com", "express"));            // shipping 12.00, total 52.00
```

## 6. Trade-offs and pitfalls

- Clients must know the keys (`"credit-card"`, `"express"`). A typo is only caught at runtime by `UnknownStrategyException`; consider an enum of keys for stricter typing.
- More classes than a `switch`. For two trivial branches that never change, a `switch` is fine.
- Strategies here are stateless and shared; a stateful strategy must not be put in a shared registry.
- `PaymentStrategy.pay` returns a receipt in-process; a real gateway call would need timeouts, idempotency and error mapping.
- Do NOT use it when the algorithm never varies or only one variant will ever exist.
- Related: State (the object switches its own strategy over time), Template Method (varies steps via inheritance instead of composition), Factory/Registry (selection), Decorator (`freeOver` wraps like a decorator).

## 7. Source and tests

- Source: [`strategy/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/)
- Demo: [`StrategyMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/StrategyMain.java)
- Test: [`StrategyTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/strategy/StrategyTest.java)

```bash
./gradlew test --tests StrategyTest
```
