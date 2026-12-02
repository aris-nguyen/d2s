# Creational patterns

Patterns that control how objects are created. Each page is based on the real code under `app/src/main/java/io/github/arisnguyen/d2s/pattern/creational/`.

| Pattern | Intent | Real-world scenario | Page |
|---|---|---|---|
| Singleton | Exactly one shared instance with global access | Process-wide configuration, feature flags and audit log | [singleton](singleton.md) |
| Builder | Build complex objects step by step, validated and immutable | HTTP request with optional headers, query, body and timeout | [builder](builder.md) |
| Factory Method | Let subclasses choose which product to create | Email, SMS and push notification services sharing one send workflow | [factory-method](factory-method.md) |
| Abstract Factory | Create families of related objects | AWS or GCP kit producing matching storage and queue | [abstract-factory](abstract-factory.md) |
| Prototype | Create objects by copying a prototype | Personalised copies of a master document template | [prototype](prototype.md) |

See also: [structural patterns](../structural/README.md).
