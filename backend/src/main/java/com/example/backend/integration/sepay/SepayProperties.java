package com.example.backend.integration.sepay;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.sepay")
public record SepayProperties(
        boolean enabled,
        String merchantId,
        String merchantSecret,
        String ipnSecret,
        URI returnBaseUrl,
        @DefaultValue("PT15M") Duration reservationTtl) {

    public static final URI CHECKOUT_URL = URI.create("https://pay-sandbox.sepay.vn/v1/checkout/init");
    public static final String API_BASE_URL = "https://pgapi-sandbox.sepay.vn";

    public SepayProperties {
        if (reservationTtl == null || reservationTtl.isZero() || reservationTtl.isNegative()) {
            throw new IllegalArgumentException("app.sepay.reservation-ttl must be positive");
        }
        if (enabled) {
            requireValue(merchantId, "app.sepay.merchant-id");
            requireValue(merchantSecret, "app.sepay.merchant-secret");
            requireValue(ipnSecret, "app.sepay.ipn-secret");
            if (!isHttpsOrigin(returnBaseUrl)) {
                throw new IllegalArgumentException("app.sepay.return-base-url must be an HTTPS origin");
            }
        }
    }

    private static void requireValue(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(property + " is required when SePay is enabled");
        }
    }

    private static boolean isHttpsOrigin(URI uri) {
        return uri != null && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                && uri.getUserInfo() == null && uri.getRawQuery() == null && uri.getRawFragment() == null
                && (uri.getRawPath().isEmpty() || "/".equals(uri.getRawPath()));
    }

    @Override
    public String toString() {
        return "SepayProperties[enabled=" + enabled + "]";
    }
}
