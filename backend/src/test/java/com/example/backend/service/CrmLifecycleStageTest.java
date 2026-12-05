package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.backend.entity.LifecycleStage;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Quy tắc xếp giai đoạn vòng đời khách (CrmProfileService.stageFor). */
class CrmLifecycleStageTest {
    private static final Instant NOW = Instant.parse("2026-12-05T00:00:00Z");
    private static final BigDecimal THRESHOLD = new BigDecimal("15");
    private static final Duration AT_RISK = Duration.ofDays(90);

    private static LifecycleStage stage(int orders, Instant lastOrder, Instant lastActivity, String score) {
        return CrmProfileService.stageFor(orders, lastOrder, lastActivity, new BigDecimal(score), NOW, THRESHOLD, AT_RISK);
    }

    private static Instant daysAgo(long days) {
        return NOW.minus(Duration.ofDays(days));
    }

    @Test
    void newAccountWithoutInterestIsLead() {
        assertEquals(LifecycleStage.LEAD, stage(0, null, null, "0"));
        assertEquals(LifecycleStage.LEAD, stage(0, null, daysAgo(1), "14.99"));
    }

    @Test
    void noOrderButHighInterestIsEngaged() {
        assertEquals(LifecycleStage.ENGAGED, stage(0, null, daysAgo(1), "15"));
        assertEquals(LifecycleStage.ENGAGED, stage(0, null, daysAgo(200), "40"));   // chưa mua thì không thể AT_RISK
    }

    @Test
    void oneOrderIsCustomerTwoOrMoreIsRepeat() {
        assertEquals(LifecycleStage.CUSTOMER, stage(1, daysAgo(10), daysAgo(2), "0"));
        assertEquals(LifecycleStage.REPEAT, stage(2, daysAgo(10), null, "0"));
        assertEquals(LifecycleStage.REPEAT, stage(5, daysAgo(10), daysAgo(1), "50"));
    }

    @Test
    void buyerInactiveFor90DaysIsAtRisk() {
        assertEquals(LifecycleStage.AT_RISK, stage(1, daysAgo(91), null, "0"));
        assertEquals(LifecycleStage.AT_RISK, stage(3, daysAgo(120), daysAgo(95), "0"));
    }

    @Test
    void recentBrowsingKeepsOldBuyerActive() {
        // Mua lâu rồi nhưng tuần này vẫn vào xem hàng → chưa phải AT_RISK.
        assertEquals(LifecycleStage.CUSTOMER, stage(1, daysAgo(200), daysAgo(3), "0"));
        assertEquals(LifecycleStage.CUSTOMER, stage(1, daysAgo(89), null, "0"));
    }
}
