# Mediator

## 1. Bài toán thực tế

Trong phòng chat, nếu mỗi người dùng phải giữ tham chiếu tới mọi người khác để gửi tin thì với N người sẽ có N*(N-1) liên kết, và các luật như "tên duy nhất", "chỉ thành viên mới được nói" hay "nhắn riêng" bị lặp lại trong mọi class người dùng.

## 2. Ý định (Intent)

Định nghĩa một đối tượng đóng gói cách một tập đối tượng tương tác với nhau, để các đối tượng chỉ tham chiếu tới mediator thay vì tham chiếu lẫn nhau.

## 3. Cấu trúc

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

| Vai trò GoF | Class |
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
    R->>R: requireMember, tạo ChatMessage
    R->>B: receive(message)
    R->>C: receive(message)
```

## 4. Phân tích cài đặt

`ChatUser` chỉ biết `ChatMediator`. Các phương thức `say` và `whisper` ủy quyền và không bao giờ chạm tới người dùng khác:

```java
public void say(String text) { room.broadcast(this, text); }
public void whisper(String recipientName, String text) { room.sendPrivate(this, recipientName, text); }
```

`ChatRoomMediator` giữ một `LinkedHashMap<String, Participant>` và áp các luật tương tác ở một nơi duy nhất:

- `join` từ chối tên trùng bằng `IllegalStateException`.
- `broadcast` và `sendPrivate` gọi `requireMember(sender)`, nên người đã rời (hoặc chưa tham gia) không thể nói.
- `sendPrivate` ném `IllegalArgumentException` nếu người nhận không tồn tại hoặc nhắn cho chính mình.
- Người gửi bị loại khỏi danh sách nhận broadcast.

Đồng thời được xử lý có chủ đích: trạng thái được đọc trong `synchronized (this)`, còn việc chuyển tin (`p.receive(message)`) diễn ra ngoài khóa, nên một participant chậm hoặc gọi ngược lại không thể chặn phòng hay gây deadlock:

```java
synchronized (this) {
    requireMember(sender);
    message = new ChatMessage(sender.name(), null, text, clock.instant());
    recipients = members.values().stream().filter(p -> p != sender).toList();
}
recipients.forEach(p -> p.receive(message));
```

`ChatUser.inbox` là `CopyOnWriteArrayList` nên nhận tin đồng thời an toàn. `Clock` được inject để timestamp xác định được.

## 5. Ví dụ sử dụng

Từ `MediatorMain`:

```java
ChatMediator room = new ChatRoomMediator();
ChatUser alice = new ChatUser("Alice", room);
ChatUser bob = new ChatUser("Bob", room);
alice.join();
bob.join();

alice.say("Hello everyone!");
bob.whisper("Alice", "Hi Alice, psst");
```

Alice chỉ nhận tin nhắn riêng của Bob, Bob chỉ nhận tin broadcast, và sau `charlie.leave()` Charlie không nhận thêm gì nữa.

## 6. Đánh đổi, cạm bẫy

- Mediator dễ phình thành "god object" khi luật tăng. Hãy giữ nó tập trung vào định tuyến và quản lý thành viên, đẩy logic nghiệp vụ ra nơi khác.
- Đây là điểm lỗi duy nhất và, do dùng `synchronized`, là điểm tranh chấp với phòng rất đông.
- Chuyển tin ngoài khóa nghĩa là người rời giữa lúc broadcast vẫn có thể nhận tin đó; đây là đánh đổi có chủ ý để tránh nghẽn.
- KHÔNG dùng khi chỉ có hai đối tượng nói chuyện trực tiếp, hoặc khi bên phát không cần biết luật của mediator (dùng Observer).
- Liên quan: Observer (thông báo một-nhiều, không có luật định tuyến), Facade (đơn giản hóa subsystem một chiều, còn mediator hai chiều), Command.

## 7. Mã nguồn và test

- Mã nguồn: [`mediator/`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/)
- Demo: [`MediatorMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/MediatorMain.java)
- Test: [`MediatorTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/behavioral/mediator/MediatorTest.java)

```bash
./gradlew test --tests MediatorTest
```
