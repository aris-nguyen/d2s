package io.github.arisnguyen.d2s.pattern.behavioral.command;

import io.github.arisnguyen.d2s.pattern.behavioral.command.AuditEntry.Action;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Shopping cart commands")
class CommandTest {

    private static final Sku LAPTOP = Sku.of("LAPTOP");
    private static final Sku PHONE = Sku.of("PHONE");

    private CartService cart;
    private OrderCommandInvoker invoker;

    @BeforeEach
    void setUp() {
        cart = new CartService(new Inventory(Map.of(LAPTOP, 10, PHONE, 20)));
        invoker = new OrderCommandInvoker(Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC));
    }

    @Nested
    @DisplayName("execute and undo")
    class ExecuteUndo {
        @Test
        @DisplayName("add reserves stock")
        void add() {
            invoker.execute(new AddItemCommand(cart, LAPTOP, 3));
            assertEquals(3, cart.cartQuantity(LAPTOP));
            assertEquals(7, cart.stockOf(LAPTOP));
            assertTrue(invoker.canUndo());
        }

        @Test
        @DisplayName("undo restores cart and stock")
        void undoAdd() {
            invoker.execute(new AddItemCommand(cart, LAPTOP, 2));
            assertTrue(invoker.undo());
            assertEquals(0, cart.cartQuantity(LAPTOP));
            assertEquals(10, cart.stockOf(LAPTOP));
            assertFalse(invoker.canUndo());
            assertTrue(cart.cart().isEmpty());
        }

        @Test
        @DisplayName("cancel releases stock and undo re-reserves it")
        void cancel() {
            cart.addItem(PHONE, 5);
            invoker.execute(new CancelItemCommand(cart, PHONE, 2));
            assertEquals(3, cart.cartQuantity(PHONE));
            assertEquals(17, cart.stockOf(PHONE));
            invoker.undo();
            assertEquals(5, cart.cartQuantity(PHONE));
            assertEquals(15, cart.stockOf(PHONE));
        }

        @Test
        @DisplayName("undo on empty history is a no-op")
        void emptyUndo() {
            assertFalse(invoker.undo());
            assertFalse(invoker.redo());
        }
    }

    @Nested
    @DisplayName("redo")
    class Redo {
        @Test
        @DisplayName("redo re-applies an undone command")
        void redo() {
            invoker.execute(new AddItemCommand(cart, LAPTOP, 2));
            invoker.undo();
            assertTrue(invoker.canRedo());
            assertTrue(invoker.redo());
            assertEquals(2, cart.cartQuantity(LAPTOP));
            assertFalse(invoker.canRedo());
            assertTrue(invoker.canUndo());
        }

        @Test
        @DisplayName("executing a new command clears the redo history")
        void newCommandClearsRedo() {
            invoker.execute(new AddItemCommand(cart, LAPTOP, 2));
            invoker.undo();
            invoker.execute(new AddItemCommand(cart, PHONE, 1));
            assertFalse(invoker.canRedo());
        }
    }

    @Nested
    @DisplayName("failures")
    class Failures {
        @Test
        @DisplayName("insufficient stock throws, is audited and is not undoable")
        void insufficient() {
            OrderCommand excessive = new AddItemCommand(cart, LAPTOP, 15);
            assertThrows(InsufficientStockException.class, () -> invoker.execute(excessive));
            assertFalse(invoker.canUndo());
            assertEquals(Action.FAILED, invoker.auditLog().get(0).action());
            assertEquals(10, cart.stockOf(LAPTOP));
        }

        @Test
        @DisplayName("guards reject null and non-positive arguments")
        void guards() {
            assertThrows(NullPointerException.class, () -> new CartService(null));
            assertThrows(IllegalArgumentException.class, () -> new AddItemCommand(cart, LAPTOP, 0));
            assertThrows(IllegalArgumentException.class, () -> Sku.of(" "));
            assertThrows(IllegalStateException.class, () -> cart.removeItem(LAPTOP, 1));
        }
    }

    @Nested
    @DisplayName("audit log")
    class Audit {
        @Test
        @DisplayName("records execute, undo and redo in order")
        void order() {
            invoker.execute(new AddItemCommand(cart, LAPTOP, 1));
            invoker.undo();
            invoker.redo();
            List<Action> actions = invoker.auditLog().stream().map(AuditEntry::action).toList();
            assertEquals(List.of(Action.EXECUTED, Action.UNDONE, Action.REDONE), actions);
            assertEquals(Instant.parse("2025-01-01T00:00:00Z"), invoker.auditLog().get(0).at());
        }

        @Test
        @DisplayName("returned log is an immutable snapshot")
        void immutable() {
            invoker.execute(new AddItemCommand(cart, LAPTOP, 1));
            List<AuditEntry> snapshot = invoker.auditLog();
            assertThrows(UnsupportedOperationException.class, snapshot::clear);
            invoker.undo();
            assertEquals(1, snapshot.size());
            assertEquals(2, invoker.auditLog().size());
        }

        @Test
        @DisplayName("cart snapshot is immutable")
        void cartSnapshot() {
            cart.addItem(PHONE, 1);
            assertThrows(UnsupportedOperationException.class, () -> cart.cart().clear());
        }
    }
}
