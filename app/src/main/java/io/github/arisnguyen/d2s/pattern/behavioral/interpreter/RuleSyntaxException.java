package io.github.arisnguyen.d2s.pattern.behavioral.interpreter;

/** Thrown by {@link RuleParser} when rule text is malformed. */
public class RuleSyntaxException extends IllegalArgumentException {

    private final int position;

    public RuleSyntaxException(String message, int position) {
        super(message + " at position " + position);
        this.position = position;
    }

    /** @return zero-based character offset of the problem */
    public int position() {
        return position;
    }
}
