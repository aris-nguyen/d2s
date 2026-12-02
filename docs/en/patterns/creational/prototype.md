# Prototype

## 1. Real-world problem

A marketing team maintains a "welcome" email template with a subject, body with `{{name}}` placeholders, headers and attachments (a PDF guide). For every new user the system needs its own copy, personalised and possibly given an extra attachment, while the master template stays pristine. Rebuilding the template from scratch each time is wasteful; handing out a shared reference lets one user's edits leak into everyone else's email.

## 2. Intent

Create new objects by copying a prototypical instance, so callers get independent objects without knowing how to build them.

## 3. Structure

```mermaid
classDiagram
    class Prototype~T~ {
        <<interface>>
        +copy() T
    }
    class DocumentTemplate {
        -String subject
        -String body
        -Map headers
        -List~Attachment~ attachments
        +header(name, value) DocumentTemplate
        +attach(Attachment) DocumentTemplate
        +render(Map values) DocumentTemplate
        +copy() DocumentTemplate
    }
    class Attachment {
        -String fileName
        -byte[] content
        +copy() Attachment
    }
    class TemplateRegistry {
        -Map templates
        +register(key, template)
        +create(key) DocumentTemplate
        +keys() Set~String~
    }
    Prototype <|.. DocumentTemplate
    Prototype <|.. Attachment
    DocumentTemplate o-- Attachment
    TemplateRegistry o-- DocumentTemplate : masters
```

`Prototype<T extends Prototype<T>>` has `T copy()`; `DocumentTemplate` and `Attachment` are concrete prototypes; `TemplateRegistry` is the prototype manager.

## 4. Implementation walkthrough

The copy is deep: mutable parts (the attachment list and each attachment's bytes) are cloned, not shared.

```java
public DocumentTemplate copy() {
    DocumentTemplate clone = new DocumentTemplate(subject, body);
    clone.headers.putAll(headers);
    for (Attachment a : attachments) {
        clone.attachments.add(a.copy());
    }
    return clone;
}
```

`Attachment` clones its `byte[]` on construction, in `content()` and in `copy()`. Because `copy()` uses constructors rather than `Object.clone()`, there is no `Cloneable` trap. `render(values)` copies first and then substitutes `{{key}}` placeholders in the copy, throwing `IllegalArgumentException` for a missing value.

The registry protects its masters on both sides:

```java
public void register(String key, DocumentTemplate template) {
    if (templates.putIfAbsent(key, template.copy()) != null) { throw new IllegalStateException(...); }
}
public DocumentTemplate create(String key) { ... return master.copy(); }
```

Storing a copy on register means the registrant cannot later corrupt the master; returning a copy on create means consumers cannot either.

## 5. Usage example (`PrototypeMain`)

```mermaid
sequenceDiagram
    participant C as Client
    participant R as TemplateRegistry
    participant M as master "welcome"
    C->>R: create("welcome")
    R->>M: copy()
    M-->>R: deep copy
    R-->>C: copy
    C->>C: render({name: Ada, product: d2s})
    C->>C: attach(coupon.txt)
```

```java
DocumentTemplate forAda = registry.create("welcome").render(Map.of("name", "Ada", "product", "d2s"));
forAda.attach(new Attachment("coupon.txt", "10% off".getBytes(StandardCharsets.UTF_8)));
DocumentTemplate forGrace = registry.create("welcome").render(Map.of("name", "Grace", "product", "d2s"));
// Ada: 2 attachments, Grace: 1, master subject still "Welcome, {{name}}!"
```

## 6. Trade-offs, pitfalls, when NOT to use

- Cheap way to get pre-configured objects without a subclass per variant, with independent state per copy.
- Deep copy is the hard part: any new mutable field must be added to `copy()` or copies silently share state. The tests (`copyMutationDoesNotLeak`, `originalMutationDoesNotLeak`) guard this.
- Do not use when objects are cheap to construct or immutable: a constructor or a record `with`-style method is enough (and an immutable object can simply be shared).
- Avoid `Cloneable`/`Object.clone()`; an explicit `copy()` method is clearer and safer.
- Objects with cyclic references or external resources (sockets, files) are hard to copy.

**Related patterns:** Builder (`ApiRequest.toBuilder()` is a copy-then-modify variation); Abstract Factory/Factory Method (can be implemented with prototypes); Composite and Decorator-heavy structures often benefit from cloning.

## 7. Source, tests, run

- [`Prototype`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/Prototype.java)
- [`DocumentTemplate`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/DocumentTemplate.java), [`Attachment`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/Attachment.java)
- [`TemplateRegistry`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/TemplateRegistry.java)
- [`PrototypeMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/prototype/PrototypeMain.java)
- [`DocumentTemplateTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/prototype/DocumentTemplateTest.java)

```bash
./gradlew test --tests DocumentTemplateTest
```
