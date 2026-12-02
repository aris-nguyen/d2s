package io.github.arisnguyen.d2s.dsa.stack.usecase;

import java.util.Objects;

import io.github.arisnguyen.d2s.dsa.stack.ArrayBasedStack;
import io.github.arisnguyen.d2s.dsa.stack.StackADT;

/**
 * Checks that (), [] and {} are balanced and properly nested in source code,
 * JSON or a math expression; any other character is ignored.
 *
 * <p>
 * <b>Why a stack:</b> the closing bracket must match the <em>most recently</em>
 * opened one that is still unclosed, which is the top of a stack. One left to
 * right pass suffices and, unlike counters, it detects interleaving such as
 * {@code "([)]"}.
 *
 * <p>
 * <b>Complexity:</b> O(n) time and O(d) extra space, d being the maximum
 * nesting depth.
 */
public final class BracketValidator {

    /** An opening bracket waiting for its partner. */
    private record Open(char bracket, int index) {
    }

    /**
     * Outcome of validation.
     *
     * @param valid      {@code true} when every bracket is matched
     * @param errorIndex zero-based index of the offending character, or -1 when valid
     * @param message    explanation of the problem, or "balanced"
     */
    public record Result(boolean valid, int errorIndex, String message) {

        static Result ok() {
            return new Result(true, -1, "balanced");
        }

        static Result error(int index, String message) {
            return new Result(false, index, message);
        }
    }

    private BracketValidator() {
    }

    /** Validates {@code text}; an empty string is balanced. */
    public static Result validate(String text) {
        Objects.requireNonNull(text, "text must not be null");
        StackADT<Open> pending = new ArrayBasedStack<>();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isOpening(c)) {
                pending.push(new Open(c, i));
            } else if (isClosing(c)) {
                if (pending.isEmpty()) {
                    return Result.error(i, "Unexpected '" + c + "' at " + i + ": nothing is open");
                }
                Open open = pending.pop();
                if (closingFor(open.bracket()) != c) {
                    return Result.error(i, "Expected '" + closingFor(open.bracket()) + "' at " + i
                            + " to close '" + open.bracket() + "' from " + open.index() + ", found '" + c + "'");
                }
            }
        }
        if (!pending.isEmpty()) {
            Open unclosed = pending.top();
            return Result.error(unclosed.index(), "Unclosed '" + unclosed.bracket() + "' at " + unclosed.index());
        }
        return Result.ok();
    }

    /** Convenience: {@code validate(text).valid()}. */
    public static boolean isBalanced(String text) {
        return validate(text).valid();
    }

    private static boolean isOpening(char c) {
        return c == '(' || c == '[' || c == '{';
    }

    private static boolean isClosing(char c) {
        return c == ')' || c == ']' || c == '}';
    }

    private static char closingFor(char open) {
        return switch (open) {
            case '(' -> ')';
            case '[' -> ']';
            case '{' -> '}';
            default -> throw new IllegalArgumentException("Not an opening bracket: " + open);
        };
    }
}
