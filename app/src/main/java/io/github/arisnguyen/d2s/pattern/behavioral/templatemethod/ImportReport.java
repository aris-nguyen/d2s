package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.List;
import java.util.Objects;

/**
 * Outcome of one import run.
 *
 * @param totalRows number of data rows found in the source
 * @param imported  number of rows successfully loaded
 * @param errors    one entry per rejected row; defensively copied
 */
public record ImportReport(int totalRows, int imported, List<RowError> errors) {

    /** A rejected row and the reason. */
    public record RowError(int rowNumber, String message) {
        public RowError {
            Objects.requireNonNull(message, "message");
        }
    }

    public ImportReport {
        Objects.requireNonNull(errors, "errors");
        errors = List.copyOf(errors);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
