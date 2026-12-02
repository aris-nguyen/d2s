package io.github.arisnguyen.d2s.dsa.list.arraylist.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Shopping cart use case")
class ShoppingCartTest {

    private ShoppingCart cart;

    @BeforeEach
    void setUp() {
        cart = new ShoppingCart();
    }

    private static CartItem item(String sku, long price, int qty) {
        return new CartItem(sku, "Item " + sku, price, qty);
    }

    @Nested
    @DisplayName("CartItem")
    class CartItemTests {
        @Test
        @DisplayName("computes line total and rejects invalid values")
        void validation() {
            assertEquals(1500, item("A", 500, 3).lineTotalCents());
            assertThrows(IllegalArgumentException.class, () -> item("A", -1, 1));
            assertThrows(IllegalArgumentException.class, () -> item("A", 1, 0));
            assertThrows(IllegalArgumentException.class, () -> item(" ", 1, 1));
            assertThrows(NullPointerException.class, () -> new CartItem(null, "n", 1, 1));
        }
    }

    @Nested
    @DisplayName("editing")
    class Editing {
        @Test
        @DisplayName("adding the same SKU merges quantities and keeps position")
        void merge() {
            cart.addItem(item("A", 100, 1));
            cart.addItem(item("B", 200, 1));
            cart.addItem(item("A", 100, 2));
            assertEquals(2, cart.lineCount());
            assertEquals(3, cart.lineAt(0).quantity());
            assertEquals(4, cart.unitCount());
            assertEquals(500, cart.totalCents());
        }

        @Test
        @DisplayName("price mismatch for the same SKU is rejected")
        void priceMismatch() {
            cart.addItem(item("A", 100, 1));
            assertThrows(IllegalArgumentException.class, () -> cart.addItem(item("A", 150, 1)));
        }

        @Test
        @DisplayName("quantity 0 removes the line; unknown SKU fails")
        void updateAndRemove() {
            cart.addItem(item("A", 100, 1));
            cart.addItem(item("B", 200, 1));
            cart.updateQuantity("A", 5);
            assertEquals(5, cart.lineAt(0).quantity());
            cart.updateQuantity("A", 0);
            assertEquals(1, cart.lineCount());
            assertEquals("B", cart.removeItem("B").sku());
            assertTrue(cart.isEmpty());
            assertThrows(IllegalArgumentException.class, () -> cart.removeItem("Z"));
            assertThrows(IllegalArgumentException.class, () -> cart.updateQuantity("B", -1));
        }

        @Test
        @DisplayName("null item is rejected")
        void nullItem() {
            assertThrows(NullPointerException.class, () -> cart.addItem(null));
        }
    }

    @Nested
    @DisplayName("pagination")
    class Pagination {
        @BeforeEach
        void fill() {
            for (int i = 0; i < 5; i++) {
                cart.addItem(item("S" + i, 100, 1));
            }
        }

        @Test
        @DisplayName("splits lines into pages in insertion order")
        void pages() {
            Page<CartItem> p0 = cart.page(0, 2);
            assertEquals(3, p0.totalPages());
            assertEquals(2, p0.items().size());
            assertTrue(p0.hasNext());
            Page<CartItem> last = cart.page(2, 2);
            assertEquals(1, last.items().size());
            assertEquals("S4", last.items().get(0).sku());
            assertFalse(last.hasNext());
        }

        @Test
        @DisplayName("page past the end is empty; invalid arguments fail")
        void edges() {
            assertTrue(cart.page(10, 2).items().isEmpty());
            assertThrows(IllegalArgumentException.class, () -> cart.page(-1, 2));
            assertThrows(IllegalArgumentException.class, () -> cart.page(0, 0));
            assertEquals(0, new ShoppingCart().page(0, 3).totalPages());
        }
    }
}
