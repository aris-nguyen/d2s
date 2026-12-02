package io.github.arisnguyen.d2s.pattern.structural.adapter;

/**
 * Target interface: the payment port the modern checkout code depends on.
 *
 * <p><b>Problem solved:</b> the application wants to talk to "a payment gateway" using typed
 * domain objects, regardless of the wire format of whichever provider sits behind it.
 *
 * <p><b>Participants:</b> {@code PaymentGateway} (Target), {@link LegacyXmlPaymentService}
 * (Adaptee), {@link XmlPaymentGatewayAdapter} (Adapter), {@link PaymentRequest} and
 * {@link PaymentResponse} (domain model).
 *
 * <p><b>When not to use:</b> if you own the provider's code, change it instead of wrapping it;
 * if the provider already speaks the target contract, an adapter is pure indirection.
 */
public interface PaymentGateway {

    /**
     * Charges the customer.
     *
     * @param request the payment to process, never {@code null}
     * @return the outcome; business declines are reported through {@link PaymentResponse#status()},
     *         not through exceptions
     * @throws PaymentGatewayException if the provider answers with something unintelligible
     */
    PaymentResponse processPayment(PaymentRequest request);
}
