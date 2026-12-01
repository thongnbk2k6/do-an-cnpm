package com.example.backend.integration.sepay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SepayRestClientTest {
    private static final String REFERENCE = "SPB_0123456789abcdef0123456789abcdef";
    private static final String API = "https://pgapi-sandbox.sepay.vn";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final SepayRestClient client = new SepayRestClient(
            new SepayProperties(true, "fixture-merchant", "fixture-secret", "fixture-ipn",
                    URI.create("https://shop.example.test"), Duration.ofMinutes(15)),
            builder);

    @Test
    void readsBackTheInvoiceEvenIfCancelReturnsAServerError() {
        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString("fixture-merchant:fixture-secret".getBytes(StandardCharsets.UTF_8));
        server.expect(requestTo(API + "/v1/order/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(content().json("{\"order_invoice_number\":\"" + REFERENCE + "\"}"))
                .andRespond(withServerError());
        server.expect(requestTo(API + "/v1/order/detail/" + REFERENCE))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, authorization))
                .andRespond(withSuccess("""
                        {"data":{"order_id":"PAY-123","order_invoice_number":"%s","order_status":"CANCELED"}}
                        """.formatted(REFERENCE), MediaType.APPLICATION_JSON));

        var invoice = client.closeAndRead(REFERENCE).orElseThrow();

        assertEquals("PAY-123", invoice.orderId());
        assertEquals("CANCELED", invoice.status());
        server.verify();
    }

    @Test
    void treatsAnInvoiceMissingAtTheGatewayAsAnEmptyResult() {
        server.expect(requestTo(API + "/v1/order/detail/" + REFERENCE))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withResourceNotFound());

        assertTrue(client.find(REFERENCE).isEmpty());
        server.verify();
    }
}
