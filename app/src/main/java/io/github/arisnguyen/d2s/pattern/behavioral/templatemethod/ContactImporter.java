package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Template Method pattern - the abstract class that fixes the import algorithm.
 *
 * <p><b>Problem:</b> contacts arrive as CSV from one partner and JSON from
 * another. The pipeline (parse, then per row validate, transform, load, with
 * errors collected into a report) is identical; only the parsing differs, and
 * teams occasionally need to tweak validation or add auditing.
 *
 * <p><b>Participants:</b> {@code ContactImporter} (abstract class with the
 * final template method {@link #importFrom(String)}); {@link CsvContactImporter}
 * and {@link JsonContactImporter} (concrete steps: {@link #parse});
 * overridable hooks {@link #validate}, {@link #transform}, {@link #beforeImport}
 * and {@link #afterImport}; the injected sink is the load step.
 *
 * <p><b>Failure model:</b> a malformed source aborts with
 * {@link ImportParseException}; a bad row, or a sink that throws for a row,
 * is recorded in the {@link ImportReport} and the import continues.
 *
 * <p><b>When not to use:</b> when variation is better expressed by composition
 * (inject a parser and a validator as strategies), or when the steps differ
 * more than they share - inheritance couples subclasses to the base class.
 */
public abstract class ContactImporter {

    private final Consumer<Contact> sink;

    /**
     * @param sink load step, called once per valid contact
     */
    protected ContactImporter(Consumer<Contact> sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /**
     * Template method: parse, then validate/transform/load every row.
     *
     * @param source the raw text content
     * @return a report of what was imported and what was rejected
     * @throws ImportParseException if the source as a whole cannot be parsed
     */
    public final ImportReport importFrom(String source) {
        Objects.requireNonNull(source, "source");
        beforeImport();
        List<RawRecord> rows = List.copyOf(parse(source));
        List<ImportReport.RowError> errors = new ArrayList<>();
        int imported = 0;
        for (RawRecord row : rows) {
            try {
                validate(row);
                sink.accept(transform(row));
                imported++;
            } catch (IllegalArgumentException | IllegalStateException e) {
                errors.add(new ImportReport.RowError(row.rowNumber(), e.getMessage()));
            }
        }
        ImportReport report = new ImportReport(rows.size(), imported, errors);
        afterImport(report);
        return report;
    }

    /** Mandatory step: turns source text into raw rows. */
    protected abstract List<RawRecord> parse(String source);

    /**
     * Hook with a default business rule: name required and e-mail must look valid.
     *
     * @throws IllegalArgumentException to reject the row
     */
    protected void validate(RawRecord row) {
        if (row.get("name").isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        String email = row.get("email").trim();
        int at = email.indexOf('@');
        if (at <= 0 || at == email.length() - 1 || email.indexOf('@', at + 1) >= 0) {
            throw new IllegalArgumentException("invalid email: '" + email + "'");
        }
    }

    /** Hook with a default mapping: trims text and lower-cases the e-mail. */
    protected Contact transform(RawRecord row) {
        return new Contact(row.get("name").trim(), row.get("email").trim().toLowerCase(Locale.ROOT));
    }

    /** Hook called before parsing; does nothing by default. */
    protected void beforeImport() {
    }

    /** Hook called with the final report; does nothing by default. */
    protected void afterImport(ImportReport report) {
    }
}
