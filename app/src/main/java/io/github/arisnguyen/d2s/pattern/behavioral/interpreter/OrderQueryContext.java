package io.github.arisnguyen.d2s.pattern.behavioral.interpreter;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable facts about an order that rules are evaluated against.
 *
 * @param attributes attribute name to value; copied, so later changes to the source are ignored
 */
public record OrderQueryContext(Map<String, Object> attributes) {

    public OrderQueryContext {
        Objects.requireNonNull(attributes, "attributes");
        attributes = Map.copyOf(attributes);
    }

    /** @return the attribute value, or empty when the attribute is absent */
    public Optional<Object> attribute(String key) {
        return Optional.ofNullable(attributes.get(Objects.requireNonNull(key, "key")));
    }
}
