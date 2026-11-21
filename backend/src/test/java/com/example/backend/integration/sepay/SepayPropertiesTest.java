package com.example.backend.integration.sepay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class SepayPropertiesTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(SepayConfiguration.class);

    @Test
    void bindsDisabledDefaultsWithAnEmptyReturnUrl() {
        context.withPropertyValues("app.sepay.return-base-url=").run(application -> {
            var properties = application.getBean(SepayProperties.class);
            assertFalse(properties.enabled());
            assertEquals(Duration.ofMinutes(15), properties.reservationTtl());
        });
    }

    @Test
    void bindsEnabledSandboxProperties() {
        context.withPropertyValues(
                "app.sepay.enabled=true",
                "app.sepay.merchant-id=fixture-merchant",
                "app.sepay.merchant-secret=fixture-merchant-secret",
                "app.sepay.ipn-secret=fixture-ipn-secret",
                "app.sepay.return-base-url=https://shop.example.test",
                "app.sepay.reservation-ttl=PT20M").run(application -> {
            var properties = application.getBean(SepayProperties.class);
            assertTrue(properties.enabled());
            assertEquals(URI.create("https://shop.example.test"), properties.returnBaseUrl());
            assertEquals(Duration.ofMinutes(20), properties.reservationTtl());
        });
    }

    @Test
    void rejectsMissingIpnSecretWhenEnabled() {
        var failure = assertThrows(IllegalArgumentException.class,
                () -> new SepayProperties(true, "fixture-merchant", "fixture-merchant-secret", " ",
                        URI.create("https://shop.example.test"), Duration.ofMinutes(15)));
        assertTrue(failure.getMessage().contains("app.sepay.ipn-secret"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "http://shop.example.test", "https://shop.example.test/checkout",
            "https://shop.example.test?query=1", "https://user@shop.example.test",
            "https://shop.example.test#result"
    })
    void rejectsInvalidReturnOriginsWhenEnabled(String origin) {
        var failure = assertThrows(IllegalArgumentException.class,
                () -> new SepayProperties(true, "fixture-merchant", "fixture-merchant-secret",
                        "fixture-ipn-secret", URI.create(origin), Duration.ofMinutes(15)));
        assertTrue(failure.getMessage().contains("app.sepay.return-base-url"));
    }

    @Test
    void rejectsNonPositiveReservationTtl() {
        var failure = assertThrows(IllegalArgumentException.class,
                () -> new SepayProperties(false, null, null, null, null, Duration.ZERO));
        assertTrue(failure.getMessage().contains("app.sepay.reservation-ttl"));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SepayProperties.class)
    static class SepayConfiguration {}
}
