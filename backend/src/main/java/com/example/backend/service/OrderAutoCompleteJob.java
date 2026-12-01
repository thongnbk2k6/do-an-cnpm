package com.example.backend.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tự chuyển DELIVERED → COMPLETED khi khách không xác nhận sau `app.orders.auto-complete-after`.
 * Mỗi đơn xử lý trong transaction riêng (OrderService.autoComplete), lỗi một đơn không ảnh hưởng đơn khác.
 */
@Component
public class OrderAutoCompleteJob {
    private static final Logger log = LoggerFactory.getLogger(OrderAutoCompleteJob.class);
    private static final int BATCH_SIZE = 100;

    private final OrderService orders;
    private final Clock clock;
    private final Duration autoCompleteAfter;

    public OrderAutoCompleteJob(OrderService orders, Clock clock,
                                @Value("${app.orders.auto-complete-after:P7D}") Duration autoCompleteAfter) {
        if (autoCompleteAfter.isNegative() || autoCompleteAfter.isZero()) {
            throw new IllegalArgumentException("app.orders.auto-complete-after must be positive");
        }
        this.orders = orders;
        this.clock = clock;
        this.autoCompleteAfter = autoCompleteAfter;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    public void completeOverdueOrders() {
        Instant cutoff = clock.instant().minus(autoCompleteAfter);
        for (UUID orderId : orders.overdueDeliveredIds(cutoff, BATCH_SIZE)) {
            try {
                orders.autoComplete(orderId, cutoff);
            } catch (RuntimeException ex) {
                log.warn("Could not auto-complete order {}", orderId, ex);
            }
        }
    }
}
