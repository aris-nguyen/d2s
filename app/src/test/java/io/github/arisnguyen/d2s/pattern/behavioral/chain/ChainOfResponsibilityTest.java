package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import io.github.arisnguyen.d2s.pattern.behavioral.chain.OrderRequest.OrderLine;
import io.github.arisnguyen.d2s.pattern.behavioral.chain.OrderRequest.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Order validation chain of responsibility")
class ChainOfResponsibilityTest {

    private final Map<String, Integer> stock = Map.of("A", 5);
    private OrderValidationPipeline pipeline;

    @BeforeEach
    void setUp() {
        pipeline = OrderValidationPipeline.builder()
                .add(new AuthenticationHandler())
                .add(new RoleAuthorizationHandler(Set.of(Role.CUSTOMER)))
                .add(new RateLimitHandler(60))
                .add(new CartValidationHandler())
                .add(new InventoryCheckHandler(sku -> stock.getOrDefault(sku, 0)))
                .build();
    }

    private static OrderRequest request(String token, Role role, int rpm, OrderLine... lines) {
        return new OrderRequest("ORD", token, role, rpm, List.of(lines));
    }

    private static String code(ValidationResult r) {
        return ((ValidationResult.Rejected) r).code();
    }

    @Nested
    @DisplayName("rejections")
    class Rejections {
        @Test
        @DisplayName("invalid token fails first with AUTH_FAILED")
        void auth() {
            // role is also wrong: proves authentication runs first
            assertEquals("AUTH_FAILED", code(pipeline.validate(request("bad", Role.GUEST, 1, new OrderLine("A", 1)))));
        }

        @Test
        @DisplayName("blank bearer token is rejected")
        void blankToken() {
            assertFalse(pipeline.validate(request("Bearer ", Role.CUSTOMER, 1, new OrderLine("A", 1))).isValid());
        }

        @Test
        @DisplayName("non-permitted role is forbidden")
        void role() {
            assertEquals("FORBIDDEN", code(pipeline.validate(request("Bearer t", Role.GUEST, 1, new OrderLine("A", 1)))));
        }

        @Test
        @DisplayName("too many requests are rate limited")
        void rate() {
            assertEquals("RATE_LIMITED", code(pipeline.validate(request("Bearer t", Role.CUSTOMER, 61, new OrderLine("A", 1)))));
        }

        @Test
        @DisplayName("empty cart is rejected")
        void emptyCart() {
            assertEquals("EMPTY_CART", code(pipeline.validate(request("Bearer t", Role.CUSTOMER, 1))));
        }

        @Test
        @DisplayName("insufficient stock is rejected with the offending SKU")
        void stockOut() {
            ValidationResult r = pipeline.validate(request("Bearer t", Role.CUSTOMER, 1, new OrderLine("A", 6)));
            assertEquals("OUT_OF_STOCK", code(r));
            assertTrue(((ValidationResult.Rejected) r).message().contains("A"));
        }
    }

    @Nested
    @DisplayName("success and short-circuit")
    class Flow {
        @Test
        @DisplayName("valid order passes all checks")
        void valid() {
            assertTrue(pipeline.validate(request("Bearer t", Role.CUSTOMER, 1, new OrderLine("A", 5))).isValid());
            assertDoesNotThrow(() -> pipeline.validateOrThrow(request("Bearer t", Role.CUSTOMER, 1, new OrderLine("A", 5))));
        }

        @Test
        @DisplayName("validateOrThrow raises ValidationException with code")
        void throwing() {
            ValidationException ex = assertThrows(ValidationException.class,
                    () -> pipeline.validateOrThrow(request(null, Role.CUSTOMER, 1, new OrderLine("A", 1))));
            assertEquals("AUTH_FAILED", ex.code());
        }

        @Test
        @DisplayName("later handlers are not invoked after a rejection")
        void shortCircuit() {
            List<String> calls = new ArrayList<>();
            OrderValidationPipeline p = OrderValidationPipeline.builder()
                    .add((r, n) -> { calls.add("1"); return ValidationResult.rejected("X", "stop"); })
                    .add((r, n) -> { calls.add("2"); return n.proceed(r); })
                    .build();
            p.validate(request("t", Role.ADMIN, 0));
            assertEquals(List.of("1"), calls);
        }
    }

    @Nested
    @DisplayName("construction guards")
    class Guards {
        @Test
        @DisplayName("order lines are defensively copied")
        void copy() {
            List<OrderLine> mutable = new ArrayList<>(List.of(new OrderLine("A", 1)));
            OrderRequest r = new OrderRequest("O", "t", Role.CUSTOMER, 0, mutable);
            mutable.clear();
            assertEquals(1, r.lines().size());
            assertThrows(UnsupportedOperationException.class, () -> r.lines().clear());
        }

        @Test
        @DisplayName("null and invalid arguments are rejected")
        void nulls() {
            assertThrows(NullPointerException.class, () -> new InventoryCheckHandler(null));
            assertThrows(IllegalArgumentException.class, () -> new OrderLine("A", 0));
            assertThrows(IllegalStateException.class, () -> OrderValidationPipeline.builder().build());
        }
    }
}
