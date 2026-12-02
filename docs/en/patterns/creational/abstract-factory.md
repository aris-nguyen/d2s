# Abstract Factory

## 1. Real-world problem

An invoicing service archives documents in object storage and announces each archive on a message queue. Customers run on AWS or GCP, and the two clouds have different naming rules and limits (S3 buckets vs GCS buckets, SQS queues vs Pub/Sub topics). Mixing an S3 bucket with a Pub/Sub topic, or scattering `if (provider == AWS)` through business code, produces inconsistent, hard-to-test setups.

## 2. Intent

Provide an interface for creating families of related objects without specifying their concrete classes, so products from one family are always used together.

## 3. Structure

```mermaid
classDiagram
    class CloudKit {
        <<interface, AbstractFactory>>
        +createStorage(name) ObjectStorage
        +createQueue(name) MessageQueue
        +provider() CloudProvider
    }
    class AwsCloudKit
    class GcpCloudKit
    class ObjectStorage {
        <<interface, AbstractProductA>>
        +put(key, content)
        +get(key) Optional~byte[]~
    }
    class MessageQueue {
        <<interface, AbstractProductB>>
        +publish(message)
        +poll() Optional~String~
    }
    class InMemoryStorage {
        <<package-private abstract>>
        #maxObjectSize() long
    }
    class InMemoryQueue {
        <<package-private abstract>>
        #maxMessageSize() int
    }
    class CloudKits {
        +forProvider(CloudProvider) CloudKit$
    }
    class DocumentArchiver {
        <<client>>
    }
    CloudKit <|.. AwsCloudKit
    CloudKit <|.. GcpCloudKit
    ObjectStorage <|.. InMemoryStorage
    MessageQueue <|.. InMemoryQueue
    InMemoryStorage <|-- S3Bucket
    InMemoryStorage <|-- GcsBucket
    InMemoryQueue <|-- SqsQueue
    InMemoryQueue <|-- PubSubTopic
    AwsCloudKit ..> S3Bucket
    AwsCloudKit ..> SqsQueue
    GcpCloudKit ..> GcsBucket
    GcpCloudKit ..> PubSubTopic
    CloudKits ..> CloudKit
    DocumentArchiver --> CloudKit
```

`S3Bucket`, `SqsQueue`, `GcsBucket` and `PubSubTopic` are private nested classes inside the concrete kits.

## 4. Implementation walkthrough

`CloudKit` declares one factory method per product in the family. Each concrete kit validates names against its vendor's rules and returns its own product:

```java
// AwsCloudKit
public ObjectStorage createStorage(String name) {
    CloudKit.check(BUCKET.matcher(CloudKit.nonNull(name)).matches(),
            "S3 bucket names are 3-63 chars of lowercase letters, digits and hyphens: " + name);
    return new S3Bucket(name);
}
```

Shared behaviour (null checks, defensive byte-array copies, size enforcement) lives in the package-private `InMemoryStorage` / `InMemoryQueue`; vendor products only override the limit, e.g. S3 simulated at 5 MiB, GCS at 10 MiB, SQS messages 256 K characters vs Pub/Sub 1 M. `CloudKits.forProvider` picks the family with an exhaustive `switch` over `CloudProvider`.

The client depends only on interfaces:

```java
public DocumentArchiver(CloudKit kit, String bucketName, String queueName) {
    this.storage = kit.createStorage(bucketName);
    this.events = kit.createQueue(queueName);
}
```

## 5. Usage example (`AbstractFactoryMain`)

```mermaid
sequenceDiagram
    participant M as Main
    participant K as CloudKits
    participant A as DocumentArchiver
    participant F as CloudKit (AWS/GCP)
    M->>K: forProvider(AWS)
    K-->>M: AwsCloudKit
    M->>A: new DocumentArchiver(kit, "acme-invoices", "invoice-events")
    A->>F: createStorage / createQueue
    M->>A: archive("inv-1001", "Invoice total: 42.00")
    A->>F: storage.put + queue.publish("archived:inv-1001")
    M->>A: read("inv-1001"), nextEvent()
```

The demo loops over `CloudProvider.values()` and runs identical code for AWS and GCP; only the kit differs.

## 6. Trade-offs, pitfalls, when NOT to use

- Guarantees product compatibility and isolates vendor rules from business code.
- Adding a new product kind (say `SecretStore`) forces changes to `CloudKit` and every concrete kit. Adding a new family (Azure) is easy.
- Overkill for a single product type: use Factory Method or a simple factory.
- Pitfall: leaking concrete types. Keep products behind interfaces and the in-memory bases package-private, as done here.
- Real SDK clients are costly to create; consider caching the kit (it is stateless here) rather than recreating it.

**Related patterns:** Factory Method (each `create*` is one); Singleton (kits are often singletons); Bridge (also separates abstraction from implementation).

## 7. Source, tests, run

- [`CloudKit`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/CloudKit.java), [`AwsCloudKit`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/AwsCloudKit.java), [`GcpCloudKit`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/GcpCloudKit.java), [`CloudKits`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/CloudKits.java)
- [`DocumentArchiver`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/DocumentArchiver.java)
- [`AbstractFactoryMain`](../../../../app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/AbstractFactoryMain.java)
- [`CloudKitTest`](../../../../app/src/test/java/io/github/arisnguyen/d2s/pattern/creational/abstractfactory/CloudKitTest.java)

```bash
./gradlew test --tests CloudKitTest
```
