package io.github.arisnguyen.d2s.pattern.creational.prototype;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mutable email/document template that is cloned and then customised per recipient.
 *
 * <p><b>Problem solved:</b> building a rich template (subject, body, headers, attachments) is
 * costly or error-prone, and most outgoing messages differ from a base template by only a few
 * fields. Cloning a pre-built prototype and tweaking the copy avoids rebuilding and avoids
 * coupling callers to how templates are assembled.
 *
 * <p><b>Participants:</b> {@link Prototype} (contract); {@code DocumentTemplate} (concrete
 * prototype, owns nested mutable state: a header map and a list of {@link Attachment}s);
 * {@link TemplateRegistry} (prototype manager that stores originals and hands out copies).
 *
 * <p><b>Deep copy:</b> {@link #copy()} duplicates the header map and every attachment (including
 * its byte array), so the clone shares no mutable state with the original.
 *
 * <p><b>When not to use:</b> if objects are cheap to construct or immutable, a constructor or
 * {@code withX} methods on a record is clearer. Cloning object graphs with cycles or external
 * resources (sockets, files) needs extra care and is usually a sign to choose another pattern.
 */
public final class DocumentTemplate implements Prototype<DocumentTemplate> {

    private String subject;
    private String body;
    private final Map<String, String> headers = new LinkedHashMap<>();
    private final List<Attachment> attachments = new ArrayList<>();

    public DocumentTemplate(String subject, String body) {
        this.subject = Objects.requireNonNull(subject, "subject must not be null");
        this.body = Objects.requireNonNull(body, "body must not be null");
    }

    public String subject() {
        return subject;
    }

    public String body() {
        return body;
    }

    public DocumentTemplate subject(String subject) {
        this.subject = Objects.requireNonNull(subject, "subject must not be null");
        return this;
    }

    public DocumentTemplate body(String body) {
        this.body = Objects.requireNonNull(body, "body must not be null");
        return this;
    }

    public DocumentTemplate header(String name, String value) {
        Objects.requireNonNull(name, "header name must not be null");
        Objects.requireNonNull(value, "header value must not be null");
        headers.put(name, value);
        return this;
    }

    public DocumentTemplate attach(Attachment attachment) {
        attachments.add(Objects.requireNonNull(attachment, "attachment must not be null"));
        return this;
    }

    /** Read-only view of the headers. */
    public Map<String, String> headers() {
        return java.util.Collections.unmodifiableMap(headers);
    }

    /** Read-only list view; the elements themselves remain mutable through their own API. */
    public List<Attachment> attachments() {
        return java.util.Collections.unmodifiableList(attachments);
    }

    /**
     * Substitutes {@code {{name}}} placeholders in the body and subject.
     *
     * @return a new template (a deep copy) with placeholders replaced; this instance is unchanged
     * @throws IllegalArgumentException if a placeholder has no value
     */
    public DocumentTemplate render(Map<String, String> values) {
        Objects.requireNonNull(values, "values must not be null");
        DocumentTemplate result = copy();
        result.subject = substitute(subject, values);
        result.body = substitute(body, values);
        return result;
    }

    @Override
    public DocumentTemplate copy() {
        DocumentTemplate clone = new DocumentTemplate(subject, body);
        clone.headers.putAll(headers);
        for (Attachment a : attachments) {
            clone.attachments.add(a.copy());
        }
        return clone;
    }

    private static String substitute(String text, Map<String, String> values) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            int open = text.indexOf("{{", i);
            int close = open < 0 ? -1 : text.indexOf("}}", open + 2);
            if (open < 0 || close < 0) {
                out.append(text, i, text.length());
                break;
            }
            out.append(text, i, open);
            String key = text.substring(open + 2, close).trim();
            String value = values.get(key);
            if (value == null) {
                throw new IllegalArgumentException("No value for placeholder '" + key + "'");
            }
            out.append(value);
            i = close + 2;
        }
        return out.toString();
    }
}
