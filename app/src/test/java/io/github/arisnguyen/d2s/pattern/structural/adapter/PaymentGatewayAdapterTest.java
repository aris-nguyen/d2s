package io.github.arisnguyen.d2s.pattern.structural.adapter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Adapter Pattern - Payment Gateway")
class PaymentGatewayAdapterTest {

    private PaymentGateway gateway;

    @BeforeEach
    void setUp() {
        gateway = new XmlPaymentGatewayAdapter(new LegacyXmlPaymentService());
    }

    private static LegacyXmlPaymentService replying(String xml) {
        return new LegacyXmlPaymentService() {
            @Override
            public String executeXmlTransaction(String payload) {
                return xml;
            }
        };
    }

    @Nested
    @DisplayName("Happy path")
    class HappyPath {
        @Test
        @DisplayName("translates request and maps a successful XML reply")
        void success() {
            PaymentResponse response = gateway.processPayment(
                    PaymentRequest.of("ORD-1001", "150.00", "USD", "alice@example.com"));

            assertTrue(response.isSuccess());
            assertTrue(response.transactionId().startsWith("LEGACY-"));
            assertTrue(response.message().contains("ORD-1001"));
        }

        @Test
        @DisplayName("sends escaped XML with currency-scaled amount to the adaptee")
        void sentXml() {
            var captured = new AtomicReference<String>();
            var spy = new LegacyXmlPaymentService() {
                @Override
                public String executeXmlTransaction(String xml) {
                    captured.set(xml);
                    return super.executeXmlTransaction(xml);
                }
            };
            new XmlPaymentGatewayAdapter(spy).processPayment(PaymentRequest.of("A&B<1>", "10.5", "USD", ""));

            assertEquals("<payment><orderId>A&amp;B&lt;1&gt;</orderId><amount>10.50</amount>"
                    + "<currency>USD</currency><email></email></payment>", captured.get());
        }
    }

    @Nested
    @DisplayName("Provider failures")
    class Failures {
        @Test
        @DisplayName("maps a provider rejection to DECLINED with no transaction id")
        void declined() {
            var adapter = new XmlPaymentGatewayAdapter(replying(
                    "<response><status>FAILED</status><transId>NONE</transId><msg>Nope</msg></response>"));
            PaymentResponse response = adapter.processPayment(PaymentRequest.of("ORD-1", "5", "EUR", null));

            assertEquals(PaymentResponse.Status.DECLINED, response.status());
            assertEquals("", response.transactionId());
            assertEquals("Nope", response.message());
        }

        @Test
        @DisplayName("throws PaymentGatewayException on a malformed reply")
        void malformed() {
            var adapter = new XmlPaymentGatewayAdapter(replying("garbage"));
            var request = PaymentRequest.of("ORD-1", "5", "EUR", null);
            assertThrows(PaymentGatewayException.class, () -> adapter.processPayment(request));
        }
    }

    @Nested
    @DisplayName("Validation")
    class Validation {
        @Test
        @DisplayName("rejects invalid request data")
        void invalidRequest() {
            Currency usd = Currency.getInstance("USD");
            assertThrows(IllegalArgumentException.class, () -> new PaymentRequest(null, BigDecimal.TEN, usd, ""));
            assertThrows(IllegalArgumentException.class,
                    () -> new PaymentRequest("O", BigDecimal.valueOf(-10), usd, ""));
            assertThrows(IllegalArgumentException.class, () -> PaymentRequest.of("O", "10", "", ""));
            assertThrows(NullPointerException.class, () -> new PaymentRequest("O", BigDecimal.TEN, null, ""));
        }

        @Test
        @DisplayName("rejects null request and null adaptee")
        void nulls() {
            assertThrows(NullPointerException.class, () -> gateway.processPayment(null));
            assertThrows(NullPointerException.class, () -> new XmlPaymentGatewayAdapter(null));
        }
    }
}
