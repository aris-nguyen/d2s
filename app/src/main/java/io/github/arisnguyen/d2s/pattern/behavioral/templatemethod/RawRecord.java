package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.Map;
import java.util.Objects;

/**
 * One source row after parsing, before any business rule is applied.
 *
 * @param rowNumber 1-based position in the source (data rows only)
 * @param fields    field name to raw text value; defensively copied
 */
public record RawRecord(int rowNumber, Map<String, String> fields) {
    public RawRecord {
        Objects.requireNonNull(fields, "fields");
        fields = Map.copyOf(fields);
    }

    /** Value of the field, or an empty string when missing. */
    public String get(String field) {
        return fields.getOrDefault(field, "");
    }
}
