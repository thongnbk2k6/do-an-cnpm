package com.example.backend.service;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SepayExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(SepayExpiryJob.class);
    private final SepayAttempts attempts;

    public SepayExpiryJob(SepayAttempts attempts) {
        this.attempts = attempts;
    }

    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT30S")
    public void expireOrders() {
        for (UUID orderId : attempts.expiredOrderIds()) {
            try {
                attempts.expire(orderId);
            } catch (RuntimeException ex) {
                log.warn("Could not expire SePay order {}", orderId, ex);
            }
        }
    }
}
