# Adapter

## 1. Real-world problem

The checkout code talks to a modern `PaymentGateway` interface using typed requests (`BigDecimal` amounts, `Currency`). The company still depends on a legacy payment processor that only accepts an XML string and answers with another XML string, using its own status words (`SUCCESS`, `FAILED`, `ERROR`) and a placeholder transaction id `NONE`. Rewriting the legacy system is not an option, and spreading XML building and parsing through the checkout code would couple it to the old format forever.

## 2. Intent

Convert the interface of an existing class into the interface clients expect, so classes with incompatible interfaces can work together.

## 3. Structure

```mermaid
classDiagram
    class PaymentGateway {
        <<interface, Target>>
        +processPayment(PaymentRequest) PaymentResponse
    }
    class XmlPaymentGatewayAdapter {
        <<Adapter>>
        -LegacyXmlPaymentService legacyService
        +processPayment(PaymentRequest) PaymentResponse
        -toXml(PaymentRequest) String
        -fromXml(String) PaymentResponse
    }
    class LegacyXmlPaymentService {
        <<Adaptee>>
        +executeXmlTransaction(String xml) String
    }
    class PaymentRequest {
        <<record>>
    }
    class PaymentResponse {
        <<record>>
        +isSuccess() boolean
    }
    class PaymentGatewayException
    PaymentGateway <|.. XmlPaymentGatewayAdapter
    XmlPaymentGatewayAdapter --> LegacyXmlPaymentService : delegates (composition)
    XmlPaymentGatewayAdapter ..> PaymentRequest
    XmlPaymentGatewayAdapter ..> PaymentResponse
    XmlPaymentGatewayAdapter ..> PaymentGatewayException : throws
```

This is an object adapter: the adaptee is held by composition, not inherited.

## 4. Implementation walkthrough

`processPayment` is a two-way translation around one delegate call:

```java
public PaymentResponse processPayment(PaymentRequest request) {
    Objects.requireNonNull(request, "request must not be null");
    return fromXml(legacyService.executeXmlTransaction(toXml(request)));
}
```

`toXml` normalises the amount to the currency's fraction digits (`setScale(request.currency().getDefaultFractionDigits(), HALF_EVEN)`, so JPY has no decimals) and XML-escapes `&`, `<`, `>` in free text. `fromXml` maps the legacy vocabulary onto the domain model: anything other than `SUCCESS` becomes `Status.DECLINED`, the sentinel `NONE` becomes an empty transaction id, and a missing `<status>` raises `PaymentGatewayException` with the raw payload. `PaymentRequest` and `PaymentResponse` are records whose compact constructors reject invalid values, so bad data never reaches the legacy service.

The adaptee is untouched; it still exposes only `executeXmlTransaction(String)`.

## 5. Usage example (`AdapterMain`)

```mermaid
sequenceDiagram
    participant C as Checkout code
    participant A as XmlPaymentGatewayAdapter
    participant L as LegacyXmlPaymentService
    C->>A: processPayment(PaymentRequest)
    A->>A: toXml(request)
    A->>L: executeXmlTransaction("<payment>...</payment>")
    L-->>A: "<response><status>SUCCESS</status>..."
    A->>A: fromXml(xml)
    A-->>C: PaymentResponse(SUCCESS, "LEGACY-xxxx")
```

```java
PaymentGateway gateway = new XmlPaymentGatewayAdapter(new LegacyXmlPaymentService());
PaymentResponse response = gateway.processPayment(
        PaymentRequest.of("ORD-1001", "150.00", "USD", "alice@example.com"));
```

The client only knows `PaymentGateway`; replacing the legacy system later means writing a new implementation of the same interface.

## 6. Trade-offs, pitfalls, when NOT to use

- Isolates legacy formats in one class and keeps the domain clean; each side can be tested separately (`PaymentGatewayAdapterTest` checks both the XML sent and the mapped result).
- Hand-rolled XML parsing (`indexOf`) is fine for a fixed demo format but fragile; use a real XML parser for production payloads.
- Adapters can hide semantic mismatches (a legacy "ERROR" is reported as `DECLINED` here); decide deliberately how to map errors and when to throw.
- Do not use an adapter if you control both sides; change the interface instead. Do not use it to add behaviour (that is Decorator) or to simplify many classes (that is Facade).

**Related patterns:** Decorator (same interface, adds behaviour); Proxy (same interface, controls access); Facade (new simpler interface over a subsystem); Bridge (designed up front, not retrofitted).

## 7. Source, tests, run

- [`PaymentGateway`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/PaymentGateway.java)
- [`XmlPaymentGatewayAdapter`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/XmlPaymentGatewayAdapter.java)
- [`LegacyXmlPaymentService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/LegacyXmlPaymentService.java)
- [`AdapterMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/adapter/AdapterMain.java)
- [`PaymentGatewayAdapterTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/adapter/PaymentGatewayAdapterTest.java)

```bash
./gradlew test --tests PaymentGatewayAdapterTest
```
