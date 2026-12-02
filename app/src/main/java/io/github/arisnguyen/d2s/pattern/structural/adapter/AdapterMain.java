package io.github.arisnguyen.d2s.pattern.structural.adapter;

/** Demo: checkout code pays through {@link PaymentGateway} without knowing the provider speaks XML. */
public class AdapterMain {
    public static void main(String[] args) {
        PaymentGateway gateway = new XmlPaymentGatewayAdapter(new LegacyXmlPaymentService());

        PaymentResponse response = gateway.processPayment(
                PaymentRequest.of("ORD-1001", "150.00", "USD", "alice@example.com"));

        System.out.println("Success: " + response.isSuccess());
        System.out.println("Txn ID: " + response.transactionId());
    }
}
