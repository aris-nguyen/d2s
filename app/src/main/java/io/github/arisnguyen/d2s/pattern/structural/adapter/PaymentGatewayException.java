package io.github.arisnguyen.d2s.pattern.structural.adapter;

/** Signals a technical failure (not a business decline) while talking to a payment provider. */
public class PaymentGatewayException extends RuntimeException {

    public PaymentGatewayException(String message) {
        super(message);
    }
}
