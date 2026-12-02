package io.github.arisnguyen.d2s.pattern.behavioral.state;

public final class StateMain {
    private StateMain() {
    }

    public static void main(String[] args) {
        Order order = new Order("ORD-2026-X");
        System.out.println("Initial status: " + order.state());

        order.pay();
        System.out.println("After pay(): " + order.state());

        order.ship();
        System.out.println("After ship(): " + order.state());

        order.deliver();
        System.out.println("After deliver(): " + order.state());

        try {
            order.cancel();
        } catch (IllegalOrderTransitionException ex) {
            System.out.println("Blocked illegal transition: " + ex.getMessage());
        }
        System.out.println("History: " + order.history());
    }
}
