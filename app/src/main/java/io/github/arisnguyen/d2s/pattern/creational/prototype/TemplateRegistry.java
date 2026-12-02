package io.github.arisnguyen.d2s.pattern.creational.prototype;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Prototype manager: stores master templates by name and hands out independent copies.
 *
 * <p><b>Problem solved:</b> callers should obtain a ready-made template by key without knowing how
 * it was assembled, and must never be able to corrupt the master. The registry keeps its own deep
 * copy on {@link #register} and returns a fresh deep copy from {@link #create}, so neither the
 * registrant nor any consumer can mutate the stored prototype.
 *
 * <p><b>When not to use:</b> for a single template, hold it in a field; a registry adds indirection
 * and a global namespace that is only worthwhile with many templates.
 */
public final class TemplateRegistry {

    private final Map<String, DocumentTemplate> templates = new ConcurrentHashMap<>();

    /**
     * Registers a master template under {@code key}.
     *
     * @throws IllegalStateException if the key is already taken
     */
    public void register(String key, DocumentTemplate template) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(template, "template must not be null");
        if (templates.putIfAbsent(key, template.copy()) != null) {
            throw new IllegalStateException("Template already registered: " + key);
        }
    }

    /**
     * Returns a fresh deep copy of the template registered under {@code key}.
     *
     * @throws IllegalArgumentException if no template is registered
     */
    public DocumentTemplate create(String key) {
        Objects.requireNonNull(key, "key must not be null");
        DocumentTemplate master = templates.get(key);
        if (master == null) {
            throw new IllegalArgumentException("Unknown template: " + key);
        }
        return master.copy();
    }

    /** Names of all registered templates. */
    public Set<String> keys() {
        return Set.copyOf(templates.keySet());
    }
}
