package io.github.arisnguyen.d2s.pattern.structural.facade;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Facade Pattern - Checkout with rollback")
class CheckoutFacadeTest {

    /** Records every subsystem call in one shared journal and can be told to fail. */
    private static final class Fakes implements InventoryService, PaymentService, ShippingService {
        final List<String> journal = new ArrayList<>();
        String failReserveSku;
        boolean failCharge;
        boolean failShipping;
        boolean failRefund;

        public void reserve(String sku, int qty) {
            if (sku.equals(failReserveSku)) {
                throw new SubsystemException("Out of stock: " + sku);
            }
            journal.add("reserve " + sku + "x" + qty);
        }
        public void release(String sku, int qty) { journal.add("release " + sku + "x" + qty); }
        public String charge(String customerId, BigDecimal amount) {
            if (failCharge) {
                throw new SubsystemException("Card declined");
            }
            journal.add("charge " + amount);
            return "PAY-1";
        }
        public void refund(String paymentId) {
            if (failRefund) {
                throw new SubsystemException("refund unavailable");
            }
            journal.add("refund " + paymentId);
        }
        public String schedule(String orderId, String address) {
            if (failShipping) {
                throw new SubsystemException("Cannot ship");
            }
            journal.add("ship " + orderId);
            return "TRK-1";
        }
        public void cancel(String trackingId) { journal.add("cancel " + trackingId); }
    }

    private Fakes fakes;
    private CheckoutFacade facade;
    private OrderRequest order;

    @BeforeEach
    void setUp() {
        fakes = new Fakes();
        facade = new CheckoutFacade(fakes, fakes, fakes);
        order = new OrderRequest("O-1", "alice", "1 Main St",
                List.of(new OrderRequest.Line("A", 1), new OrderRequest.Line("B", 2)), new BigDecimal("30"));
    }

    @Nested
    @DisplayName("Successful checkout")
    class Success {
        @Test
        @DisplayName("runs inventory, payment, shipping in order and confirms")
        void confirmed() {
            var result = assertInstanceOf(CheckoutResult.Confirmed.class, facade.checkout(order));

            assertEquals("PAY-1", result.paymentId());
            assertEquals("TRK-1", result.trackingId());
            assertEquals(List.of("reserve Ax1", "reserve Bx2", "charge 30", "ship O-1"), fakes.journal);
        }
    }

    @Nested
    @DisplayName("Rollback on failure")
    class Rollback {
        @Test
        @DisplayName("out of stock on the 2nd line releases the 1st and never charges")
        void inventoryFails() {
            fakes.failReserveSku = "B";

            var failed = assertInstanceOf(CheckoutResult.Failed.class, facade.checkout(order));

            assertEquals(CheckoutResult.Step.INVENTORY, failed.failedStep());
            assertEquals(List.of("reserve Ax1", "release Ax1"), fakes.journal);
        }

        @Test
        @DisplayName("declined card releases all reservations in reverse order")
        void paymentFails() {
            fakes.failCharge = true;

            var failed = assertInstanceOf(CheckoutResult.Failed.class, facade.checkout(order));

            assertEquals(CheckoutResult.Step.PAYMENT, failed.failedStep());
            assertEquals("Card declined", failed.reason());
            assertEquals(List.of("reserve Ax1", "reserve Bx2", "release Bx2", "release Ax1"), fakes.journal);
        }

        @Test
        @DisplayName("shipping failure refunds payment then releases stock")
        void shippingFails() {
            fakes.failShipping = true;

            var failed = assertInstanceOf(CheckoutResult.Failed.class, facade.checkout(order));

            assertEquals(CheckoutResult.Step.SHIPPING, failed.failedStep());
            assertEquals(List.of("reserve Ax1", "reserve Bx2", "charge 30", "refund PAY-1", "release Bx2", "release Ax1"),
                    fakes.journal);
            assertTrue(failed.compensationErrors().isEmpty());
        }

        @Test
        @DisplayName("a failing compensation is reported and the rest still run")
        void compensationFails() {
            fakes.failShipping = true;
            fakes.failRefund = true;

            var failed = assertInstanceOf(CheckoutResult.Failed.class, facade.checkout(order));

            assertEquals(List.of("refund PAY-1: refund unavailable"), failed.compensationErrors());
            assertTrue(fakes.journal.containsAll(List.of("release Bx2", "release Ax1")));
        }
    }

    @Nested
    @DisplayName("Validation")
    class Validation {
        @Test
        @DisplayName("rejects null collaborators and null order")
        void nulls() {
            assertThrows(NullPointerException.class, () -> new CheckoutFacade(null, fakes, fakes));
            assertThrows(NullPointerException.class, () -> new CheckoutFacade(fakes, null, fakes));
            assertThrows(NullPointerException.class, () -> new CheckoutFacade(fakes, fakes, null));
            assertThrows(NullPointerException.class, () -> facade.checkout(null));
        }

        @Test
        @DisplayName("rejects malformed orders")
        void badOrders() {
            var lines = List.of(new OrderRequest.Line("A", 1));
            assertThrows(IllegalArgumentException.class, () -> new OrderRequest(" ", "c", "a", lines, BigDecimal.ONE));
            assertThrows(IllegalArgumentException.class, () -> new OrderRequest("o", "c", "a", List.of(), BigDecimal.ONE));
            assertThrows(IllegalArgumentException.class, () -> new OrderRequest("o", "c", "a", lines, BigDecimal.ZERO));
            assertThrows(IllegalArgumentException.class, () -> new OrderRequest.Line("A", 0));
        }

        @Test
        @DisplayName("order lines are defensively copied")
        void immutableLines() {
            var lines = new ArrayList<>(List.of(new OrderRequest.Line("A", 1)));
            var req = new OrderRequest("o", "c", "a", lines, BigDecimal.ONE);
            lines.clear();
            assertEquals(1, req.lines().size());
        }
    }
}
