package io.github.arisnguyen.d2s.pattern.behavioral.command;

import java.util.Map;

/** Demo of cart commands with undo, redo and audit log. */
public class CommandMain {

    public static void main(String[] args) {
        Sku laptop = Sku.of("LAPTOP");
        Sku phone = Sku.of("PHONE");
        CartService cart = new CartService(new Inventory(Map.of(laptop, 10, phone, 20)));
        OrderCommandInvoker invoker = new OrderCommandInvoker();

        invoker.execute(new AddItemCommand(cart, laptop, 2));
        invoker.execute(new AddItemCommand(cart, phone, 3));
        System.out.println("Cart: " + cart.cart());

        invoker.undo();
        System.out.println("After undo: " + cart.cart());

        invoker.redo();
        System.out.println("After redo: " + cart.cart());

        System.out.println("=== Audit log ===");
        invoker.auditLog().forEach(System.out::println);
    }
}
