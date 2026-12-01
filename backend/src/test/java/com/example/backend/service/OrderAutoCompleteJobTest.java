package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderAutoCompleteJobTest {
    private static final Instant NOW = Instant.parse("2026-12-08T08:00:00Z");
    private final OrderService orders = mock(OrderService.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void completesEachOverdueOrderAndKeepsGoingAfterAFailure() {
        Instant cutoff = NOW.minus(Duration.ofDays(7));
        UUID first = UUID.randomUUID(), broken = UUID.randomUUID(), last = UUID.randomUUID();
        when(orders.overdueDeliveredIds(cutoff, 100)).thenReturn(List.of(first, broken, last));
        when(orders.autoComplete(broken, cutoff)).thenThrow(new IllegalStateException("boom"));

        new OrderAutoCompleteJob(orders, clock, Duration.ofDays(7)).completeOverdueOrders();

        verify(orders).autoComplete(first, cutoff);
        verify(orders).autoComplete(broken, cutoff);
        verify(orders).autoComplete(last, cutoff);
    }

    @Test
    void rejectsNonPositiveDelay() {
        assertThrows(IllegalArgumentException.class, () -> new OrderAutoCompleteJob(orders, clock, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new OrderAutoCompleteJob(orders, clock, Duration.ofMinutes(-1)));
    }
}
