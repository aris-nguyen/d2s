package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Visitor: tax and shipping over a sealed cart")
class VisitorTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private final TaxAndShippingCalculatorVisitor calculator = new TaxAndShippingCalculatorVisitor();

    @Nested
    @DisplayName("tax and shipping visitor")
    class TaxAndShipping {
        @Test
        @DisplayName("each item type has its own rule")
        void perType() {
            assertEquals(new ItemCharges(bd("2.50"), bd("2.00")),
                    new CartItem.Book("DDD", bd("50.00"), 1).accept(calculator));
            assertEquals(new ItemCharges(bd("12.00"), bd("10.00")),
                    new CartItem.Electronic("Mouse", bd("80.00"), 1).accept(calculator));
            assertEquals(new ItemCharges(bd("0.00"), bd("5.00")),
                    new CartItem.Food("Chocolate", bd("20.00"), 1).accept(calculator));
        }

        @Test
        @DisplayName("charges are summed across a mixed cart")
        void mixedCart() {
            List<CartItem> items = List.of(
                    new CartItem.Book("DDD", bd("50.00"), 1),
                    new CartItem.Electronic("Mouse", bd("80.00"), 1),
                    new CartItem.Food("Chocolate", bd("20.00"), 1));

            ItemCharges charges = calculator.chargesFor(items);

            assertEquals(0, bd("14.50").compareTo(charges.tax()));
            assertEquals(0, bd("17.00").compareTo(charges.shipping()));
            assertEquals(0, bd("31.50").compareTo(charges.total()));
        }

        @Test
        @DisplayName("quantity multiplies both tax and shipping")
        void quantity() {
            ItemCharges c = new CartItem.Book("Pack", bd("10.00"), 3).accept(calculator);
            assertEquals(0, bd("1.50").compareTo(c.tax()));
            assertEquals(0, bd("6.00").compareTo(c.shipping()));
        }

        @Test
        @DisplayName("an empty cart costs nothing extra")
        void emptyCart() {
            assertEquals(ItemCharges.ZERO, calculator.chargesFor(List.of()));
        }
    }

    @Nested
    @DisplayName("generic result type")
    class GenericResult {
        @Test
        @DisplayName("another visitor returns String without touching the items")
        void labels() {
            ItemLabelVisitor labels = new ItemLabelVisitor();
            assertEquals("[BOOK] DDD x2", new CartItem.Book("DDD", bd("1"), 2).accept(labels));
            assertEquals("[FOOD] Tea x1", new CartItem.Food("Tea", bd("1"), 1).accept(labels));
        }
    }

    @Nested
    @DisplayName("validation")
    class Validation {
        @Test
        @DisplayName("invalid items are rejected at construction")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> new CartItem.Book(" ", bd("1"), 1));
            assertThrows(IllegalArgumentException.class, () -> new CartItem.Book("A", bd("-1"), 1));
            assertThrows(IllegalArgumentException.class, () -> new CartItem.Food("A", bd("1"), 0));
            assertThrows(NullPointerException.class, () -> new CartItem.Food(null, bd("1"), 1));
            assertThrows(NullPointerException.class, () -> calculator.chargesFor(null));
        }
    }
}
