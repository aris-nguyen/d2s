package io.github.arisnguyen.d2s.pattern.structural.composite;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Composite Pattern - Product bundle pricing")
class ProductBundleCompositeTest {

    private final CatalogItem kit = Bundle.of("Kit", "10",
            Product.of("Laptop", "1000"),
            Product.of("Desk", "500"),
            Bundle.of("Cables", "20", Product.of("HDMI", "10"), Product.of("Hub", "40")));

    @Nested
    @DisplayName("Pricing")
    class Pricing {
        @Test
        @DisplayName("a product is priced at its list price, scaled to cents")
        void leaf() {
            assertEquals(new BigDecimal("19.50"), Product.of("Pen", "19.5").price());
        }

        @Test
        @DisplayName("a bundle applies its discount to the sum of its children")
        void flatBundle() {
            assertEquals(new BigDecimal("90.00"), Bundle.of("B", "10", Product.of("a", "40"), Product.of("b", "60")).price());
        }

        @Test
        @DisplayName("nested bundles discount at every level")
        void nested() {
            // cables: (10+40)*0.8 = 40 ; kit: (1000+500+40)*0.9 = 1386
            assertEquals(new BigDecimal("1386.00"), kit.price());
        }

        @Test
        @DisplayName("0% leaves the total unchanged and 100% makes it free")
        void discountBounds() {
            assertEquals(new BigDecimal("30.00"), Bundle.of("B", "0", Product.of("a", "30")).price());
            assertEquals(new BigDecimal("0.00"), Bundle.of("B", "100", Product.of("a", "30")).price());
        }
    }

    @Nested
    @DisplayName("Traversal")
    class Traversal {
        @Test
        @DisplayName("products() flattens leaves depth-first")
        void flatten() {
            assertEquals(List.of("Laptop", "Desk", "HDMI", "Hub"), kit.products().map(Product::name).toList());
        }

        @Test
        @DisplayName("describe() renders an indented tree")
        void describe() {
            String expected = """
                    Kit [-10%] - 1386.00
                      Laptop - 1000.00
                      Desk - 500.00
                      Cables [-20%] - 40.00
                        HDMI - 10.00
                        Hub - 40.00""";
            assertEquals(expected, kit.describe());
        }

        @Test
        @DisplayName("consumers can switch exhaustively over the sealed hierarchy")
        void exhaustiveSwitch() {
            String kind = switch (kit) {
                case Product p -> "product";
                case Bundle b -> "bundle of " + b.items().size();
            };
            assertEquals("bundle of 3", kind);
        }
    }

    @Nested
    @DisplayName("Immutability and validation")
    class Validation {
        @Test
        @DisplayName("bundle copies its children defensively")
        void defensiveCopy() {
            var children = new ArrayList<CatalogItem>(List.of(Product.of("a", "10")));
            var bundle = new Bundle("B", BigDecimal.ZERO, children);
            children.add(Product.of("b", "10"));

            assertEquals(1, bundle.items().size());
            assertThrows(UnsupportedOperationException.class, () -> bundle.items().add(Product.of("c", "1")));
        }

        @Test
        @DisplayName("rejects invalid products and bundles")
        void invalid() {
            assertThrows(IllegalArgumentException.class, () -> Product.of(" ", "1"));
            assertThrows(IllegalArgumentException.class, () -> Product.of("a", "-1"));
            assertThrows(NullPointerException.class, () -> new Product(null, BigDecimal.ONE));
            assertThrows(IllegalArgumentException.class, () -> Bundle.of("B", "101", Product.of("a", "1")));
            assertThrows(IllegalArgumentException.class, () -> Bundle.of("B", "-1", Product.of("a", "1")));
            assertThrows(IllegalArgumentException.class, () -> Bundle.of("B", "10"));
            assertThrows(NullPointerException.class, () -> new Bundle("B", BigDecimal.ZERO, null));
        }
    }
}
