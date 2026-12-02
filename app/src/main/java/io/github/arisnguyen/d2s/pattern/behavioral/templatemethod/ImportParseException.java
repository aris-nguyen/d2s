package io.github.arisnguyen.d2s.pattern.behavioral.templatemethod;

/** The source as a whole is malformed, so no row can be trusted; the import is aborted. */
public final class ImportParseException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ImportParseException(String message) {
        super(message);
    }
}
