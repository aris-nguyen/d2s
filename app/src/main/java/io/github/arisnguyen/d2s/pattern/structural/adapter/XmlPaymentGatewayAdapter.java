package io.github.arisnguyen.d2s.pattern.structural.adapter;

import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Object Adapter that lets {@link LegacyXmlPaymentService} be used as a {@link PaymentGateway}.
 *
 * <p><b>Problem solved:</b> translates the typed request into the legacy XML dialect (escaping
 * user-controlled values) and maps the XML reply back to a {@link PaymentResponse}, so no caller
 * ever sees XML.
 *
 * <p><b>Participants:</b> implements the Target ({@link PaymentGateway}), composes the Adaptee.
 * Composition (not inheritance) keeps the adaptee swappable and its API hidden.
 *
 * <p><b>When not to use:</b> a hand-rolled tag extractor is fine for this flat, trusted format; for
 * rich or nested XML use a real parser (JAXB/StAX) inside the adapter.
 */
public final class XmlPaymentGatewayAdapter implements PaymentGateway {

    private final LegacyXmlPaymentService legacyService;

    public XmlPaymentGatewayAdapter(LegacyXmlPaymentService legacyService) {
        this.legacyService = Objects.requireNonNull(legacyService, "legacyService must not be null");
    }

    @Override
    public PaymentResponse processPayment(PaymentRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return fromXml(legacyService.executeXmlTransaction(toXml(request)));
    }

    private static String toXml(PaymentRequest request) {
        String amount = request.amount()
                .setScale(request.currency().getDefaultFractionDigits(), RoundingMode.HALF_EVEN)
                .toPlainString();
        return "<payment><orderId>" + escape(request.orderId()) + "</orderId>"
                + "<amount>" + amount + "</amount>"
                + "<currency>" + request.currency().getCurrencyCode() + "</currency>"
                + "<email>" + escape(request.customerEmail()) + "</email></payment>";
    }

    private static PaymentResponse fromXml(String xml) {
        if (xml == null) {
            throw new PaymentGatewayException("Legacy service returned no response");
        }
        String status = tag(xml, "status")
                .orElseThrow(() -> new PaymentGatewayException("Missing <status> in response: " + xml));
        String transId = tag(xml, "transId").filter(id -> !"NONE".equals(id)).orElse("");
        String msg = tag(xml, "msg").orElse("");
        var outcome = "SUCCESS".equalsIgnoreCase(status)
                ? PaymentResponse.Status.SUCCESS : PaymentResponse.Status.DECLINED;
        return new PaymentResponse(transId, outcome, msg);
    }

    private static Optional<String> tag(String xml, String name) {
        String open = "<" + name + ">";
        int start = xml.indexOf(open);
        int end = xml.indexOf("</" + name + ">");
        if (start == -1 || end < start) {
            return Optional.empty();
        }
        return Optional.of(unescape(xml.substring(start + open.length(), end).trim()));
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String unescape(String value) {
        return value.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }
}
