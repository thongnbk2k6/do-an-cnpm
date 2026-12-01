package com.example.backend.integration.sepay;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public final class SepayWire {
    private SepayWire() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Event(
            @JsonProperty("notification_type") String notificationType,
            Order order,
            Transaction transaction) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Order(
            @JsonProperty("order_id") String orderId,
            @JsonProperty("order_invoice_number") String invoice,
            @JsonProperty("order_status") String status,
            @JsonProperty("order_currency") String currency,
            @JsonProperty("order_amount") String amount,
            List<Transaction> transactions) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Transaction(
            String id,
            @JsonProperty("transaction_type") String type,
            @JsonProperty("transaction_status") String status,
            @JsonProperty("transaction_currency") String currency,
            @JsonProperty("transaction_amount") String amount,
            @JsonProperty("payment_method") String method) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Detail(Order data) {}
}
