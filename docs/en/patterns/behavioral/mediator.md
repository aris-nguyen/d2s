# Mediator

## 1. Real-world problem

In a chat room, every user would need a reference to every other user to send them messages. With N users that is N*(N-1) links, and rules such as "unique names", "only members may speak" or "private whisper" would be duplicated in every user class.

## 2. Intent

Define an object that encapsulates how a set of objects interact, so the objects refer to the mediator instead of to each other.

## 3. Structure

```mermaid
classDiagram
    class ChatMediator {
        <<interface>>
        +join(Participant)
        +leave(Participant)
        +broadcast(Participant, String)
        +sendPrivate(Participant, String, String)
        +memberNames() Set
    }
    class ChatRoomMediator {
        -members Map
    }
    class Participant {
        <<interface>>
        +name() String
        +receive(ChatMessage)
    }
    class ChatUser {
        +join()
        +leave()
        +say(String)
        +whisper(String, String)
        +inbox() List
    }
    class ChatMessage {
        <<record>>
    }
    ChatMediator <|.. ChatRoomMediator
    Participant <|.. ChatUser
    ChatRoomMediator o-- Participant
    ChatUser --> ChatMediator : room
    ChatRoomMediator ..> ChatMessage : creates
```

| GoF role | Class |
|---|---|
| Mediator | `ChatMediator` |
| ConcreteMediator | `ChatRoomMediator` |
| Colleague | `Participant` |
| ConcreteColleague | `ChatUser` |

```mermaid
sequenceDiagram
    participant A as Alice (ChatUser)
    participant R as ChatRoomMediator
    participant B as Bob
    participant C as Charlie
    A->>R: broadcast(alice, "Hello")
    R->>R: requireMember, build ChatMessage
    R->>B: receive(message)
    R->>C: receive(message)
```

## 4. Implementation walkthrough

`ChatUser` knows only the `ChatMediator`. Its `say` and `whisper` methods delegate and never touch other users:

```java
public void say(String text) { room.broadcast(this, text); }
public void whisper(String recipientName, String text) { room.sendPrivate(this, recipientName, text); }
```

`ChatRoomMediator` keeps a `LinkedHashMap<String, Participant>` and enforces the interaction rules in one place:

- `join` rejects a duplicate name with `IllegalStateException`.
- `broadcast` and `sendPrivate` call `requireMember(sender)`, so someone who has left (or never joined) cannot speak.
- `sendPrivate` throws `IllegalArgumentException` for an unknown recipient or for whispering to oneself.
- The sender is excluded from broadcast recipients.

Concurrency is handled deliberately: state is read inside `synchronized (this)`, but delivery (`p.receive(message)`) happens outside the lock, so a slow or re-entrant participant cannot block the room or deadlock it:

```java
synchronized (this) {
    requireMember(sender);
    message = new ChatMessage(sender.name(), null, text, clock.instant());
    recipients = members.values().stream().filter(p -> p != sender).toList();
}
recipients.forEach(p -> p.receive(message));
```

`ChatUser.inbox` is a `CopyOnWriteArrayList`, so concurrent delivery is safe. The `Clock` is injected for deterministic timestamps.

## 5. Usage example

From `MediatorMain`:

```java
ChatMediator room = new ChatRoomMediator();
ChatUser alice = new ChatUser("Alice", room);
ChatUser bob = new ChatUser("Bob", room);
alice.join();
bob.join();

alice.say("Hello everyone!");
bob.whisper("Alice", "Hi Alice, psst");
```

Alice receives only Bob's whisper, Bob receives only the broadcast, and after `charlie.leave()` Charlie no longer receives anything.

## 6. Trade-offs and pitfalls

- The mediator tends to become a "god object" as rules grow. Keep it focused on routing and membership, and push domain logic elsewhere.
- It is a single point of failure and, with `synchronized`, a contention point for very busy rooms.
- Delivering outside the lock means a user who leaves mid-broadcast may still get that one message; that is a conscious trade for liveness.
- Do NOT use it for two objects that simply talk to each other, or when you want publishers not to know about the mediator's rules (use Observer).
- Related: Observer (one-to-many notification, no routing rules), Facade (simplifies a subsystem one-way, a mediator is two-way), Command.

## 7. Source and tests

- Source: [`mediator/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/)
- Demo: [`MediatorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/MediatorMain.java)
- Test: [`MediatorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/MediatorTest.java)

```bash
./gradlew test --tests MediatorTest
```
