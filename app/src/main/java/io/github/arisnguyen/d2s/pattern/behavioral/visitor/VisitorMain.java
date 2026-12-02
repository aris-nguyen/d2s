package io.github.arisnguyen.d2s.pattern.behavioral.visitor;

import java.math.BigDecimal;
import java.util.List;

public final class VisitorMain {
    private VisitorMain() {
    }

    public static void main(String[] args) {
        List<CartItem> cart = List.of(
                new CartItem.Book("Clean Code", new BigDecimal("40.00"), 1),
                new CartItem.Electronic("Mechanical Keyboard", new BigDecimal("120.00"), 1),
                new CartItem.Food("Organic Coffee Beans", new BigDecimal("25.00"), 2));

        ItemLabelVisitor labels = new ItemLabelVisitor();
        cart.forEach(item -> System.out.println(item.accept(labels)));

        ItemCharges charges = new TaxAndShippingCalculatorVisitor().chargesFor(cart);
        System.out.println("Total Tax: " + charges.tax());
        System.out.println("Total Shipping: " + charges.shipping());
        System.out.println("Total Additional Costs: " + charges.total());
    }
}
