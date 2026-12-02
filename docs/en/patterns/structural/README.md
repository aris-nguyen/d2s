# Structural patterns

Patterns that compose classes and objects into larger structures. Each page is based on the real code under `app/src/main/java/io/github/arisnguyen/d2s/pattern/structural/`.

| Pattern | Intent | Real-world scenario | Page |
|---|---|---|---|
| Adapter | Make an incompatible interface fit the one clients expect | Modern `PaymentGateway` over a legacy XML payment service | [adapter](adapter.md) |
| Bridge | Vary abstraction and implementation independently | Alert and summary notifications over email, SMS and Slack | [bridge](bridge.md) |
| Composite | Treat single objects and groups uniformly | Products and nested discounted bundles in a catalog | [composite](composite.md) |
| Decorator | Add responsibilities dynamically by wrapping | API client with auth header, retry and logging | [decorator](decorator.md) |
| Facade | One simple interface over a subsystem | Checkout orchestrating inventory, payment and shipping with rollback | [facade](facade.md) |
| Flyweight | Share fine-grained state to save memory | Thousands of map markers sharing a few icon styles | [flyweight](flyweight.md) |
| Proxy | A surrogate that controls access | Lazy, caching and access-controlled video service | [proxy](proxy.md) |

See also: [creational patterns](../creational/README.md).
