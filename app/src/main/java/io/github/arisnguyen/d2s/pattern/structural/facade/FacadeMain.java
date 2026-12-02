package io.github.arisnguyen.d2s.pattern.structural.facade;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Demo: the caller only knows {@link CheckoutFacade}; the second order fails at shipping and rolls back. */
public class FacadeMain {

    public static void main(String[] args) {
        var stock = new HashMap<>(Map.of("BOOK", 5));
        InventoryService inventory = new InventoryService() {
            public void reserve(String sku, int qty) {
                if (stock.getOrDefault(sku, 0) < qty) {
                    throw new SubsystemException("Out of stock: " + sku);
                }
                stock.merge(sku, -qty, Integer::sum);
            }
            public void release(String sku, int qty) {
                stock.merge(sku, qty, Integer::sum);
            }
        };
        PaymentService payment = new PaymentService() {
            public String charge(String customerId, BigDecimal amount) {
                return "PAY-" + customerId;
            }
            public void refund(String paymentId) {
                System.out.println("Refunded " + paymentId);
            }
        };
        ShippingService shipping = new ShippingService() {
            public String schedule(String orderId, String address) {
                if (address.startsWith("Moon")) {
                    throw new SubsystemException("Cannot ship to " + address);
                }
                return "TRK-" + orderId;
            }
            public void cancel(String trackingId) {
                System.out.println("Cancelled " + trackingId);
            }
        };

        var checkout = new CheckoutFacade(inventory, payment, shipping);
        var lines = List.of(new OrderRequest.Line("BOOK", 2));

        System.out.println(checkout.checkout(new OrderRequest("O-1", "alice", "1 Main St", lines, new BigDecimal("40"))));
        System.out.println(checkout.checkout(new OrderRequest("O-2", "bob", "Moon base", lines, new BigDecimal("40"))));
        System.out.println("Stock left: " + stock);
    }
}
