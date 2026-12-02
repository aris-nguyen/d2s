package io.github.arisnguyen.d2s.pattern.behavioral.iterator;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Demo: walking a paginated order history with a plain for-each loop. */
public class IteratorMain {

    public static void main(String[] args) {
        List<OrderSummary> orders = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            orders.add(new OrderSummary("ORD-" + i, Instant.parse("2025-01-01T00:00:00Z").plusSeconds(i * 3600L),
                    BigDecimal.valueOf(10L * i)));
        }
        OrderHistoryApi api = new OrderHistoryApi(orders, 3);

        for (OrderSummary order : api.history()) {
            System.out.println(order.id() + " total=" + order.total() + " (remote calls so far: " + api.calls() + ")");
        }
    }
}
