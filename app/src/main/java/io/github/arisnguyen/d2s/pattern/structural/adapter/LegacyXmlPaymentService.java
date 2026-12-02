package io.github.arisnguyen.d2s.pattern.structural.adapter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Adaptee: a third-party payment service we cannot change. It consumes and produces XML strings
 * and has its own vocabulary ({@code status}, {@code transId}, {@code msg}).
 */
public class LegacyXmlPaymentService {

    public String executeXmlTransaction(String xmlPayload) {
        if (xmlPayload == null || !xmlPayload.contains("<payment>")) {
            return response("ERROR", "NONE", "Invalid XML");
        }
        String orderId = extractTag(xmlPayload, "orderId");
        try {
            if (new BigDecimal(extractTag(xmlPayload, "amount")).signum() <= 0) {
                return response("FAILED", "NONE", "Amount must be positive");
            }
        } catch (NumberFormatException e) {
            return response("FAILED", "NONE", "Invalid amount format");
        }
        String transId = "LEGACY-" + UUID.randomUUID().toString().substring(0, 8);
        return response("SUCCESS", transId, "Processed order " + orderId);
    }

    private static String response(String status, String transId, String msg) {
        return "<response><status>" + status + "</status><transId>" + transId + "</transId><msg>" + msg
                + "</msg></response>";
    }

    private static String extractTag(String xml, String tag) {
        String open = "<" + tag + ">";
        int start = xml.indexOf(open);
        int end = xml.indexOf("</" + tag + ">");
        return start != -1 && end > start ? xml.substring(start + open.length(), end).trim() : "";
    }
}
