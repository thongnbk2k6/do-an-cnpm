package com.example.backend.integration.sepay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.backend.entity.Customer;
import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.Payment;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SepayCheckoutSignerTest {
    private static final String MERCHANT_SECRET = "fixture-merchant-secret";
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void matchesTheReferenceSignatureInSepayFieldOrder() {
        var fields = new LinkedHashMap<String, String>();
        fields.put("signature", "ignored-input-signature");
        fields.put("success_url", "https://shop.example.test/checkout/result/42?tag=a,b");
        fields.put("operation", "PURCHASE");
        fields.put("customer_id", "");
        fields.put("order_description", "Đơn hàng 42");
        fields.put("payment_method", "BANK_TRANSFER");
        fields.put("order_amount", "50000");
        fields.put("merchant", "fixture-merchant");
        fields.put("order_invoice_number", "SPB_fixture");
        fields.put("currency", "VND");
        fields.put("error_url", "0");
        fields.put("cancel_url", "https://shop.example.test/checkout/result/42?sepay=cancel");

        assertEquals("Wbs4cXb/ixvvb6LxL8h7CTEic8VddRnVA4jHIwiaOpE=",
                SepayCheckoutSigner.signatureOf(fields, MERCHANT_SECRET));
    }

    @Test
    void buildsASandboxFormFromTheStoredPaymentAndOrder() {
        CustomerOrder order = pendingOrder();
        Payment payment = Payment.pendingSepay(order, NOW);

        var form = signer().sign(order, payment);

        assertEquals(URI.create("https://pay-sandbox.sepay.vn/v1/checkout/init"), form.action());
        assertEquals(List.of("order_amount", "merchant", "currency", "operation", "order_description",
                        "order_invoice_number", "payment_method", "success_url", "error_url", "cancel_url", "signature"),
                form.fields().stream().map(SepayCheckoutSigner.Field::name).toList());
        var values = form.fields().stream().collect(Collectors.toMap(
                SepayCheckoutSigner.Field::name, SepayCheckoutSigner.Field::value));
        assertEquals("50000", values.get("order_amount"));
        assertEquals("fixture-merchant", values.get("merchant"));
        assertEquals("VND", values.get("currency"));
        assertEquals("PURCHASE", values.get("operation"));
        assertEquals("BANK_TRANSFER", values.get("payment_method"));
        assertEquals(payment.getProviderReference(), values.get("order_invoice_number"));
        String result = "https://shop.example.test/checkout/result/" + order.getId();
        assertEquals(result + "?sepay=success", values.get("success_url"));
        assertEquals(result + "?sepay=error", values.get("error_url"));
        assertEquals(result + "?sepay=cancel", values.get("cancel_url"));
        assertEquals(SepayCheckoutSigner.signatureOf(values, MERCHANT_SECRET), values.get("signature"));
    }

    @Test
    void rejectsPaymentForADifferentOrder() {
        Payment payment = Payment.pendingSepay(pendingOrder(), NOW);

        assertThrows(IllegalArgumentException.class, () -> signer().sign(pendingOrder(), payment));
    }

    private static CustomerOrder pendingOrder() {
        var user = new User(UUID.randomUUID(), "test@example.test", "Test Customer", "fixture", Role.CUSTOMER);
        var customer = new Customer(user, null);
        return CustomerOrder.pendingSepay(customer, 50000, "An", "123", "Street", "Ward", "Province",
                NOW, NOW.plus(Duration.ofMinutes(15)), UUID.randomUUID());
    }

    private static SepayCheckoutSigner signer() {
        return new SepayCheckoutSigner(new SepayProperties(true, "fixture-merchant", MERCHANT_SECRET,
                "fixture-ipn-secret", URI.create("https://shop.example.test/"), Duration.ofMinutes(15)));
    }
}
