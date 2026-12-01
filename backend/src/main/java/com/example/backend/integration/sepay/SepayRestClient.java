package com.example.backend.integration.sepay;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SepayRestClient {
    private static final Logger log = LoggerFactory.getLogger(SepayRestClient.class);
    private final RestClient rest;

    @Autowired
    public SepayRestClient(SepayProperties properties) {
        this(properties, RestClient.builder().requestFactory(requestFactory()));
    }

    SepayRestClient(SepayProperties properties, RestClient.Builder builder) {
        builder.baseUrl(SepayProperties.API_BASE_URL);
        if (properties.merchantId() != null && !properties.merchantId().isBlank()
                && properties.merchantSecret() != null && !properties.merchantSecret().isBlank()) {
            builder.defaultHeaders(headers -> headers.setBasicAuth(properties.merchantId(), properties.merchantSecret()));
        }
        rest = builder.build();
    }

    private static JdkClientHttpRequestFactory requestFactory() {
        var http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));

        return factory;
    }

    public Optional<SepayWire.Order> find(String reference) {
        try {
            var response = rest.get()
                    .uri("/v1/order/detail/{reference}", reference)
                    .retrieve().toEntity(SepayWire.Detail.class);
            SepayWire.Detail body = response.getBody();
            if (!response.getStatusCode().is2xxSuccessful() || body == null || body.data() == null
                    || !reference.equals(body.data().invoice())) {
                throw unavailable();
            }
            return Optional.of(body.data());
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        } catch (RestClientException ex) {
            log.warn("SePay lookup failed for invoice {} ({})", reference, ex.getClass().getSimpleName());
            throw unavailable();
        }
    }

    public Optional<SepayWire.Order> closeAndRead(String reference) {
        try {
            rest.post().uri("/v1/order/cancel")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("order_invoice_number", reference))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            log.warn("SePay close response uncertain for invoice {} ({})", reference, ex.getClass().getSimpleName());
        }
        // A failed response can follow a successful close or an intervening capture.
        return find(reference);
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Chưa thể xác minh giao dịch với SePay. Vui lòng thử lại.");
    }
}
