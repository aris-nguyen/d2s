package io.github.arisnguyen.d2s.pattern.behavioral.interpreter;

import java.util.Objects;

/**
 * Abstract syntax tree of a discount / eligibility rule such as
 * {@code (amount > 100 AND customerType == "VIP") OR NOT isFirstOrder == false}.
 *
 * <p><b>Problem:</b> marketing changes eligibility rules often; encoding each variant as Java
 * code means a deployment per tweak. A small grammar lets rules live in configuration.
 *
 * <p><b>Participants:</b> abstract expression (this sealed interface), terminal expressions
 * ({@link Equals}, {@link GreaterThan}, {@link LessThan}), non-terminal expressions
 * ({@link And}, {@link Or}, {@link Not}), {@link OrderQueryContext} (the interpreted
 * facts) and {@link RuleParser} (text to tree).
 *
 * <p><b>Do not use</b> for large or performance-critical grammars (use a parser generator) or
 * when rules need loops, functions or variables (embed a scripting engine instead).
 */
public sealed interface RuleExpression {

    /** Evaluates this expression against the given facts. */
    boolean interpret(OrderQueryContext context);

    /** Logical conjunction; short-circuits. */
    record And(RuleExpression left, RuleExpression right) implements RuleExpression {
        public And {
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
        }

        @Override
        public boolean interpret(OrderQueryContext context) {
            return left.interpret(context) && right.interpret(context);
        }
    }

    /** Logical disjunction; short-circuits. */
    record Or(RuleExpression left, RuleExpression right) implements RuleExpression {
        public Or {
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
        }

        @Override
        public boolean interpret(OrderQueryContext context) {
            return left.interpret(context) || right.interpret(context);
        }
    }

    /** Logical negation. */
    record Not(RuleExpression operand) implements RuleExpression {
        public Not {
            Objects.requireNonNull(operand, "operand");
        }

        @Override
        public boolean interpret(OrderQueryContext context) {
            return !operand.interpret(context);
        }
    }

    /** True when the attribute equals the expected value; numbers compare by numeric value. */
    record Equals(String attribute, Object expected) implements RuleExpression {
        public Equals {
            Objects.requireNonNull(attribute, "attribute");
            Objects.requireNonNull(expected, "expected");
        }

        @Override
        public boolean interpret(OrderQueryContext context) {
            return context.attribute(attribute).map(actual -> {
                if (actual instanceof Number a && expected instanceof Number e) {
                    return Double.compare(a.doubleValue(), e.doubleValue()) == 0;
                }
                return expected.equals(actual);
            }).orElse(false);
        }
    }

    /** True when the attribute is a number strictly greater than the threshold. */
    record GreaterThan(String attribute, double threshold) implements RuleExpression {
        public GreaterThan {
            Objects.requireNonNull(attribute, "attribute");
        }

        @Override
        public boolean interpret(OrderQueryContext context) {
            return context.attribute(attribute)
                    .map(v -> v instanceof Number n && n.doubleValue() > threshold)
                    .orElse(false);
        }
    }

    /** True when the attribute is a number strictly less than the threshold. */
    record LessThan(String attribute, double threshold) implements RuleExpression {
        public LessThan {
            Objects.requireNonNull(attribute, "attribute");
        }

        @Override
        public boolean interpret(OrderQueryContext context) {
            return context.attribute(attribute)
                    .map(v -> v instanceof Number n && n.doubleValue() < threshold)
                    .orElse(false);
        }
    }
}
