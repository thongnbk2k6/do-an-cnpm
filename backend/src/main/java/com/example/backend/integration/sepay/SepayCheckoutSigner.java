package com.example.backend.integration.sepay;

import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class SepayCheckoutSigner {
    private static final String ALGORITHM = "HmacSHA256";
    private static final List<String> SIGNED_FIELDS = List.of(
            "order_amount", "merchant", "currency", "operation", "order_description",
            "order_invoice_number", "customer_id", "payment_method", "success_url", "error_url", "cancel_url");

    private final SepayProperties properties;

    public SepayCheckoutSigner(SepayProperties properties) {
        this.properties = properties;
    }

    public Form sign(CustomerOrder order, Payment payment) {
        if (!properties.enabled()) {
            throw new IllegalStateException("SePay checkout is disabled");
        }
        if (!order.getId().equals(payment.getOrderId()) || order.getStatus() != OrderStatus.PENDING_PAYMENT
                || payment.getStatus() != PaymentStatus.PENDING || payment.getAmount() <= 0
                || payment.getProviderReference() == null) {
            throw new IllegalArgumentException("Checkout requires a pending payment for the order");
        }

        String result = properties.returnBaseUrl().resolve("/checkout/result/" + order.getId()).toString();
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("order_amount", Long.toString(payment.getAmount()));
        fields.put("merchant", properties.merchantId());
        fields.put("currency", "VND");
        fields.put("operation", "PURCHASE");
        fields.put("order_description", "Smart PC Builder " + payment.getProviderReference());
        fields.put("order_invoice_number", payment.getProviderReference());
        fields.put("payment_method", "BANK_TRANSFER");
        fields.put("success_url", result + "?sepay=success");
        fields.put("error_url", result + "?sepay=error");
        fields.put("cancel_url", result + "?sepay=cancel");
        fields.put("signature", signatureOf(fields, properties.merchantSecret()));

        return new Form(SepayProperties.CHECKOUT_URL,
                fields.entrySet().stream().map(entry -> new Field(entry.getKey(), entry.getValue())).toList());
    }

    static String signatureOf(Map<String, String> fields, String secret) {
        StringJoiner payload = new StringJoiner(",");
        for (String field : SIGNED_FIELDS) {
            String value = fields.get(field);
            if (value != null && !value.isEmpty() && !"0".equals(value)) {
                payload.add(field + "=" + value);
            }
        }

        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return Base64.getEncoder().encodeToString(mac.doFinal(payload.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot sign SePay checkout form", ex);
        }
    }

    public record Form(URI action, List<Field> fields) {}
    public record Field(String name, String value) {}
}
