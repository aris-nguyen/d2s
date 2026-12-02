package io.github.arisnguyen.d2s.dsa.stack.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Bracket validator use case")
class BracketValidatorTest {

    @Nested
    @DisplayName("balanced input")
    class Balanced {
        @ParameterizedTest
        @ValueSource(strings = { "", "no brackets", "()", "([]{})", "if (a[0] > {1}) { run(); }", "((((()))))" })
        @DisplayName("is accepted")
        void accepted(String text) {
            assertTrue(BracketValidator.isBalanced(text));
            assertEquals(-1, BracketValidator.validate(text).errorIndex());
        }
    }

    @Nested
    @DisplayName("invalid input")
    class Invalid {
        @Test
        @DisplayName("reports the unexpected closing bracket")
        void unexpectedClose() {
            BracketValidator.Result result = BracketValidator.validate("x + y)");
            assertFalse(result.valid());
            assertEquals(5, result.errorIndex());
        }

        @Test
        @DisplayName("reports interleaved brackets at the wrong closer")
        void mismatch() {
            BracketValidator.Result result = BracketValidator.validate("([)]");
            assertFalse(result.valid());
            assertEquals(2, result.errorIndex());
            assertTrue(result.message().contains("Expected ']'"));
        }

        @Test
        @DisplayName("reports the innermost unclosed opener")
        void unclosed() {
            BracketValidator.Result result = BracketValidator.validate("{ [ ( ) ] ");
            assertFalse(result.valid());
            assertEquals(0, result.errorIndex());
        }

        @Test
        @DisplayName("rejects null input")
        void nullInput() {
            assertThrows(NullPointerException.class, () -> BracketValidator.validate(null));
        }
    }
}
