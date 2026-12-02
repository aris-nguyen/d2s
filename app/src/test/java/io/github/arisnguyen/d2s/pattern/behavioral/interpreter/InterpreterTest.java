package io.github.arisnguyen.d2s.pattern.behavioral.interpreter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Rule interpreter")
class InterpreterTest {

    private static OrderQueryContext ctx(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return new OrderQueryContext(m);
    }

    @Nested
    @DisplayName("expression tree")
    class Tree {
        @Test
        @DisplayName("Equals handles strings, absent attributes and numeric types")
        void equalsExpr() {
            RuleExpression e = new RuleExpression.Equals("status", "PAID");
            assertTrue(e.interpret(ctx("status", "PAID")));
            assertFalse(e.interpret(ctx("status", "PENDING")));
            assertFalse(e.interpret(ctx()));
            assertTrue(new RuleExpression.Equals("qty", 3.0).interpret(ctx("qty", 3)));
        }

        @Test
        @DisplayName("GreaterThan and LessThan are strict and ignore non-numbers")
        void comparisons() {
            RuleExpression gt = new RuleExpression.GreaterThan("total", 100);
            assertTrue(gt.interpret(ctx("total", 150.0)));
            assertFalse(gt.interpret(ctx("total", 100.0)));
            assertFalse(gt.interpret(ctx("total", "lots")));
            RuleExpression lt = new RuleExpression.LessThan("total", 100);
            assertTrue(lt.interpret(ctx("total", 50)));
            assertFalse(lt.interpret(ctx()));
        }

        @Test
        @DisplayName("And, Or and Not combine results")
        void logic() {
            RuleExpression t = new RuleExpression.Equals("a", true);
            RuleExpression f = new RuleExpression.Equals("a", false);
            OrderQueryContext c = ctx("a", true);
            assertTrue(new RuleExpression.Or(f, t).interpret(c));
            assertFalse(new RuleExpression.And(f, t).interpret(c));
            assertTrue(new RuleExpression.Not(f).interpret(c));
        }

        @Test
        @DisplayName("null operands are rejected and context is copied")
        void guards() {
            assertThrows(NullPointerException.class, () -> new RuleExpression.Not(null));
            Map<String, Object> src = new HashMap<>(Map.of("x", 1));
            OrderQueryContext c = new OrderQueryContext(src);
            src.put("x", 2);
            assertEquals(1, c.attribute("x").orElseThrow());
            assertThrows(UnsupportedOperationException.class, () -> c.attributes().clear());
        }
    }

    @Nested
    @DisplayName("parser")
    class Parser {
        private final RuleParser parser = new RuleParser();

        @Test
        @DisplayName("parses the VIP discount rule from text")
        void vipRule() {
            RuleExpression rule = parser.parse(
                    "(amount > 100 AND customerType == \"VIP\") OR couponCode == \"FREESHIP\"");
            assertTrue(rule.interpret(ctx("amount", 120.0, "customerType", "VIP", "couponCode", "NONE")));
            assertTrue(rule.interpret(ctx("amount", 20.0, "customerType", "GUEST", "couponCode", "FREESHIP")));
            assertFalse(rule.interpret(ctx("amount", 50.0, "customerType", "GUEST", "couponCode", "NONE")));
        }

        @Test
        @DisplayName("builds the expected tree and respects precedence")
        void precedence() {
            assertEquals(
                    new RuleExpression.Or(
                            new RuleExpression.Equals("a", true),
                            new RuleExpression.And(
                                    new RuleExpression.Equals("b", true),
                                    new RuleExpression.Not(new RuleExpression.LessThan("c", 5)))),
                    parser.parse("a == true or b == true and not c < 5"));
        }

        @Test
        @DisplayName("NOT negates a parenthesised group")
        void not() {
            RuleExpression rule = parser.parse("NOT (isFirstOrder == true OR amount < 10)");
            assertTrue(rule.interpret(ctx("isFirstOrder", false, "amount", 50)));
            assertFalse(rule.interpret(ctx("isFirstOrder", true, "amount", 50)));
        }

        @Test
        @DisplayName("malformed rules report a position")
        void errors() {
            assertThrows(RuleSyntaxException.class, () -> parser.parse(""));
            assertThrows(RuleSyntaxException.class, () -> parser.parse("amount >"));
            assertThrows(RuleSyntaxException.class, () -> parser.parse("amount > \"x\""));
            assertThrows(RuleSyntaxException.class, () -> parser.parse("(a == 1"));
            assertThrows(RuleSyntaxException.class, () -> parser.parse("a == 1 b == 2"));
            assertThrows(RuleSyntaxException.class, () -> parser.parse("a = 1"));
            assertThrows(RuleSyntaxException.class, () -> parser.parse("a == \"open"));
            RuleSyntaxException ex = assertThrows(RuleSyntaxException.class, () -> parser.parse("a == 1 #"));
            assertEquals(7, ex.position());
            assertThrows(NullPointerException.class, () -> parser.parse(null));
        }
    }
}
