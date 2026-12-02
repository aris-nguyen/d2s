package io.github.arisnguyen.d2s.pattern.behavioral.chain;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Demo of the order validation pipeline. */
public class ChainOfResponsibilityMain {

    public static void main(String[] args) {
        Map<String, Integer> stock = Map.of("SKU-BOOK", 10, "SKU-PEN", 5);
        OrderValidationPipeline pipeline = OrderValidationPipeline.builder()
                .add(new AuthenticationHandler())
                .add(new RoleAuthorizationHandler(Set.of(OrderRequest.Role.CUSTOMER)))
                .add(new RateLimitHandler(60))
                .add(new CartValidationHandler())
                .add(new InventoryCheckHandler(sku -> stock.getOrDefault(sku, 0)))
                .build();

        run(pipeline, new OrderRequest("ORD-1001", "Bearer secret", OrderRequest.Role.CUSTOMER, 15,
                List.of(new OrderRequest.OrderLine("SKU-BOOK", 3))));
        run(pipeline, new OrderRequest("ORD-1002", null, OrderRequest.Role.CUSTOMER, 10,
                List.of(new OrderRequest.OrderLine("SKU-BOOK", 1))));
        run(pipeline, new OrderRequest("ORD-1003", "Bearer secret", OrderRequest.Role.CUSTOMER, 5,
                List.of(new OrderRequest.OrderLine("SKU-PEN", 20))));
    }

    private static void run(OrderValidationPipeline pipeline, OrderRequest request) {
        System.out.println(request.orderId() + " -> " + pipeline.validate(request));
    }
}
