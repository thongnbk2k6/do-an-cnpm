package com.example.backend;

import static org.junit.jupiter.api.Assertions.*;

import com.example.backend.service.FlashSaleOutboxJob;
import com.example.backend.service.FlashSaleCache;
import com.example.backend.dto.flashsale.CurrentFlashSaleResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

/** Chạy với Redis thật; bỏ qua nếu máy chạy test không có Redis. */
@SpringBootTest
class FlashSaleOutboxIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired StringRedisTemplate redis;
    @Autowired FlashSaleOutboxJob worker;
    @Autowired FlashSaleCache cache;

    @Test
    void committedEventInvalidatesCacheAndCanBeRetried() {
        try {
            redis.hasKey("flash:version");
        } catch (RuntimeException ex) {
            Assumptions.assumeTrue(false, "Redis không sẵn sàng");
        }
        UUID orderId = UUID.randomUUID();
        Long eventId = jdbc.queryForObject("""
                insert into flash_sale_outbox(order_id) values (?) returning id
                """, Long.class, orderId);
        try {
            redis.opsForValue().set("flash:current", "test", Duration.ofSeconds(10));
            worker.process();
            assertNotNull(jdbc.queryForObject("select processed_at from flash_sale_outbox where id = ?",
                    java.sql.Timestamp.class, eventId));
            assertNull(redis.opsForValue().get("flash:current"));
            worker.process();
            assertEquals(1, jdbc.queryForObject("select count(*) from flash_sale_outbox where id = ?",
                    Integer.class, eventId));
        } finally {
            jdbc.update("delete from flash_sale_outbox where id = ?", eventId);
        }
    }

    @Test
    void cacheRoundTripsAndInvalidationBlocksOldWriters() {
        try {
            redis.hasKey("flash:version");
        } catch (RuntimeException ex) {
            Assumptions.assumeTrue(false, "Redis không sẵn sàng");
        }
        Instant now = Instant.now();
        var sale = new CurrentFlashSaleResponse(UUID.randomUUID(), "Sale test", now.minusSeconds(60),
                now.plusSeconds(60), "SALE", null, null, null, "#E53935", List.of());
        String version = cache.version();
        cache.put(version, sale);
        assertEquals(sale.id(), cache.get(now).orElseThrow().id());
        cache.invalidateAfterCommit();
        assertTrue(cache.get(now).isEmpty());
        cache.put(version, sale);
        assertTrue(cache.get(now).isEmpty());
    }
}
