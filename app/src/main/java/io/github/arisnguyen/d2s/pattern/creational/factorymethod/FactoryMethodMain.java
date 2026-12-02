package io.github.arisnguyen.d2s.pattern.creational.factorymethod;

import java.util.List;

/** Demo: client code treats every channel uniformly through {@link NotificationService}. */
public final class FactoryMethodMain {

    private FactoryMethodMain() {
    }

    public static void main(String[] args) {
        List<NotificationService> services = List.of(
                new EmailNotificationService(System.out::println),
                new SmsNotificationService(System.out::println),
                new PushNotificationService(System.out::println));

        Notification email = new Notification("ada@example.com", "Order shipped", "Your order is on its way.");
        Notification sms = new Notification("+14155550123", "", "Your code is 123456");
        Notification push = new Notification("device-token-1", "Order shipped", "Tap to track.");

        System.out.println(services.get(0).send(email));
        System.out.println(services.get(1).send(sms));
        System.out.println(services.get(2).send(push));

        try {
            services.get(1).send(email); // an email address is not a phone number
        } catch (InvalidNotificationException e) {
            System.out.println("Rejected: " + e.getMessage());
        }
    }
}
