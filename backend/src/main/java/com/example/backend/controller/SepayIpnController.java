package com.example.backend.controller;

import com.example.backend.integration.sepay.SepayProperties;
import com.example.backend.integration.sepay.SepayWire;
import com.example.backend.service.SepayPaymentService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.json.JsonMapper;

@RestController
public class SepayIpnController {
    public static final String PATH = "/api/v1/integrations/payments/sepay/ipn";
    private static final int MAX_BODY_BYTES = 64 * 1024;

    private final SepayProperties properties;
    private final SepayPaymentService payments;
    private final ObjectReader eventReader;

    public SepayIpnController(SepayProperties properties, SepayPaymentService payments, JsonMapper mapper) {
        this.properties = properties;
        this.payments = payments;
        this.eventReader = mapper.readerFor(SepayWire.Event.class).with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    @PostMapping(path = PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> receive(HttpServletRequest request) throws IOException {
        authenticate(request);
        SepayWire.Event event = readEvent(request);

        switch (event.notificationType()) {
            case "ORDER_PAID" -> {
                if (event.transaction() == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing transaction");
                }
                payments.applyCapture(event.order(), event.transaction());
            }
            case "TRANSACTION_VOID" -> payments.recordVoid(event.order(), event.transaction());
            default -> throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Unsupported IPN event");
        }
        return ResponseEntity.ok().build();
    }

    private void authenticate(HttpServletRequest request) {
        String expected = properties.ipnSecret();
        if (expected == null || expected.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "IPN is not configured");
        }
        var supplied = request.getHeaders("X-Secret-Key");
        String secret = supplied.hasMoreElements() ? supplied.nextElement() : null;
        if (secret == null || supplied.hasMoreElements() || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid IPN credentials");
        }
    }

    private SepayWire.Event readEvent(HttpServletRequest request) throws IOException {
        // Authenticate first and bound the bytes read even when the request has no Content-Length.
        if (request.getContentLengthLong() > MAX_BODY_BYTES) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "IPN payload is too large");
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "IPN payload is too large");
        }
        SepayWire.Event event;
        try {
            event = eventReader.readValue(body);
        } catch (JacksonException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid IPN JSON");
        }
        if (event == null || event.notificationType() == null || event.order() == null
                || event.order().invoice() == null || event.order().invoice().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing event type or order invoice");
        }
        return event;
    }
}
