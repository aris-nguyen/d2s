# Factory Method

## 1. Real-world problem

A shop sends order updates by email, SMS and push. Every channel follows the same workflow (validate, log "sending", deliver, log "delivered"), but each has its own rules (email address format, E.164 phone numbers, 160-character SMS, 65-character push titles) and its own sender. Copy-pasting the workflow per channel lets the logging and error handling drift apart.

## 2. Intent

Define an interface for creating an object, but let subclasses decide which class to instantiate, so the shared algorithm never depends on a concrete product.

## 3. Structure

```mermaid
classDiagram
    class NotificationService {
        <<abstract, Creator>>
        #createSender() NotificationSender*
        #validate(Notification)*
        +channel() Channel*
        +send(Notification) DeliveryReceipt
    }
    class EmailNotificationService
    class SmsNotificationService
    class PushNotificationService
    class NotificationSender {
        <<sealed interface, Product>>
        +deliver(Notification) DeliveryReceipt
    }
    class EmailSender
    class SmsSender
    class PushSender
    NotificationService <|-- EmailNotificationService
    NotificationService <|-- SmsNotificationService
    NotificationService <|-- PushNotificationService
    NotificationSender <|.. EmailSender
    NotificationSender <|.. SmsSender
    NotificationSender <|.. PushSender
    EmailNotificationService ..> EmailSender : createSender()
    SmsNotificationService ..> SmsSender : createSender()
    PushNotificationService ..> PushSender : createSender()
    NotificationService ..> NotificationSender : uses
```

## 4. Implementation walkthrough

`NotificationService.send` is a `final` template: it validates, logs, calls the factory method, logs the result.

```java
public final DeliveryReceipt send(Notification notification) {
    try { validate(notification); }
    catch (InvalidNotificationException e) {
        log.accept("[" + channel() + "] rejected: " + e.getMessage());
        throw e;
    }
    log.accept("[" + channel() + "] sending to " + notification.recipient());
    DeliveryReceipt receipt = createSender().deliver(notification);
    log.accept("[" + channel() + "] delivered " + receipt.messageId());
    return receipt;
}
```

Subclasses supply the variation points. `SmsNotificationService` returns its own product and its own rules:

```java
@Override protected NotificationSender createSender() { return new SmsSender(); }
@Override protected void validate(Notification n) {
    require(E164.matcher(n.recipient()).matches(), "invalid phone number (E.164 expected): " + n.recipient());
    require(n.body().length() <= MAX_LENGTH, "sms body exceeds " + MAX_LENGTH + " characters");
}
```

`NotificationSender` is a `sealed interface permits EmailSender, SmsSender, PushSender`, so the set of products is closed and checked by the compiler. Each sender returns a `DeliveryReceipt` with ids such as `sms-1`.

## 5. Usage example (`FactoryMethodMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant S as SmsNotificationService
    participant P as SmsSender
    C->>S: send(notification)
    S->>S: validate()
    S->>S: log "sending"
    S->>S: createSender()
    S->>P: deliver(notification)
    P-->>S: DeliveryReceipt(SMS, "sms-1", ...)
    S-->>C: receipt
```

The demo keeps services in a `List<NotificationService>` and calls the same `send` on each. Sending an email address through the SMS service logs `rejected` and throws `InvalidNotificationException`.

## 6. Trade-offs, pitfalls, when NOT to use

- Adding a channel means one new service and one new sender, with no change to `NotificationService`.
- One subclass per product can proliferate classes. If the product is chosen from a runtime value and there is no shared workflow, a simple static factory or a `switch` (like `CloudKits.forProvider`) is simpler.
- Pitfall: calling overridable methods from a constructor. Here `createSender()` is called per send, not in the constructor.
- Making `send` `final` protects the template from being overridden and bypassing validation.

**Related patterns:** Template Method (here `send` is exactly that, with the factory method as one step); Abstract Factory (a family of factory methods); Prototype as an alternative that clones instead of subclassing.

## 7. Source, tests, run

- [`NotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/NotificationService.java)
- [`SmsNotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/SmsNotificationService.java), [`EmailNotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/EmailNotificationService.java), [`PushNotificationService`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/PushNotificationService.java)
- [`NotificationSender`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/NotificationSender.java)
- [`FactoryMethodMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/FactoryMethodMain.java)
- [`NotificationServiceTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/factorymethod/NotificationServiceTest.java)

```bash
./gradlew test --tests NotificationServiceTest
```
