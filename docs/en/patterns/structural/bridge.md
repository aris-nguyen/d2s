# Bridge

## 1. Real-world problem

An operations platform sends two kinds of notifications (a critical alert, a nightly summary) over three channels (email, SMS, Slack). Subclassing every combination gives `AlertEmail`, `AlertSms`, `AlertSlack`, `SummaryEmail`, ... and every new channel or message type multiplies the classes. The message type (what to say) and the channel (how to deliver) change independently.

## 2. Intent

Decouple an abstraction from its implementation so the two can vary independently.

## 3. Structure

```mermaid
classDiagram
    class Notification {
        <<abstract sealed, Abstraction>>
        -DeliveryChannel channel
        #compose(recipient) Message*
        +send(recipient) DeliveryReceipt
    }
    class AlertNotification {
        <<RefinedAbstraction>>
        -Severity severity
        -String description
    }
    class SummaryNotification {
        <<RefinedAbstraction>>
        -String title
        -List~String~ items
    }
    class DeliveryChannel {
        <<interface, Implementor>>
        +name() String
        +deliver(Message) DeliveryReceipt
    }
    class EmailChannel
    class SmsChannel
    class SlackChannel
    class Message {
        <<record>>
        recipient, subject, body
    }
    Notification <|-- AlertNotification
    Notification <|-- SummaryNotification
    Notification o--> DeliveryChannel : bridge
    DeliveryChannel <|.. EmailChannel
    DeliveryChannel <|.. SmsChannel
    DeliveryChannel <|.. SlackChannel
    Notification ..> Message : compose
    DeliveryChannel ..> Message
```

## 4. Implementation walkthrough

The abstraction holds the bridge (the `channel` reference) and fixes the algorithm; subclasses only decide content:

```java
public abstract sealed class Notification permits AlertNotification, SummaryNotification {
    private final DeliveryChannel channel;
    protected abstract Message compose(String recipient);
    public final DeliveryReceipt send(String recipient) {
        return channel.deliver(compose(recipient));
    }
}
```

`AlertNotification.compose` builds subject `"[CRITICAL] Alert"`; `SummaryNotification.compose` renders `"- item"` bullets, or "Nothing to report." for an empty list, and copies its list with `List.copyOf`. Neither knows how delivery works.

Each channel owns its own rules and formatting, with the common `Message` as the contract:

```java
// SmsChannel: phone check, and truncation to MAX_LENGTH = 160
if (text.length() > MAX_LENGTH) text = text.substring(0, MAX_LENGTH - 3) + "...";
// SlackChannel: target must start with # or @, body is "*subject*\nbody"
```

`EmailChannel` requires `@` in the recipient and formats `Subject: ...`. A new channel is just another `DeliveryChannel` implementation (the `customChannel` test plugs in a recording channel); a new message type is another `Notification` subclass.

## 5. Usage example (`BridgeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant N as AlertNotification
    participant S as SmsChannel
    C->>N: send("+15551234567")
    N->>N: compose(recipient)
    N->>S: deliver(Message)
    S->>S: validate phone, truncate to 160
    S-->>N: DeliveryReceipt("sms", ...)
    N-->>C: receipt
```

```java
Notification alert = new AlertNotification(new SmsChannel(), Severity.CRITICAL, "Database primary is down");
Notification digest = new SummaryNotification(new SlackChannel(), "Nightly build",
        List.of("42 tests passed", "1 flaky test retried"));
alert.send("+15551234567");  digest.send("#ci");
```

## 6. Trade-offs, pitfalls, when NOT to use

- M message types plus N channels cost M+N classes instead of M x N.
- The two hierarchies must be designed up front around a stable `Message` contract; a poorly chosen contract leaks channel concerns (here, SMS truncation lives in the channel, not the notification).
- Not worth it if only one dimension varies; plain polymorphism or a strategy is simpler.
- Pitfall: letting the abstraction peek at the concrete channel (`instanceof`) breaks the bridge.
- `Notification` is `sealed`, so adding a message type means editing its `permits` list; remove it if you need open extension.

**Related patterns:** Adapter (retrofits two existing interfaces; Bridge is designed up front); Strategy (same structure, but about swapping an algorithm); Abstract Factory can build the right channel family.

## 7. Source, tests, run

- [`Notification`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/Notification.java), [`AlertNotification`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/AlertNotification.java), [`SummaryNotification`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/SummaryNotification.java)
- [`DeliveryChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/DeliveryChannel.java), [`EmailChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/EmailChannel.java), [`SmsChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/SmsChannel.java), [`SlackChannel`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/SlackChannel.java)
- [`BridgeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/bridge/BridgeMain.java)
- [`NotificationBridgeTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/structural/bridge/NotificationBridgeTest.java)

```bash
./gradlew test --tests NotificationBridgeTest
```
