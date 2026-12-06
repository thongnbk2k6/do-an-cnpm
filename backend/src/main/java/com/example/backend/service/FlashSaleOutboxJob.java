package com.example.backend.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Xử lý lại các sự kiện đã commit nếu Redis hoặc backend tạm ngừng hoạt động. */
@Component
@ConditionalOnProperty(name = "app.flash-sale.redis-enabled", havingValue = "true", matchIfMissing = true)
public class FlashSaleOutboxJob {
    private static final Logger log = LoggerFactory.getLogger(FlashSaleOutboxJob.class);
    private static final DefaultRedisScript<Long> INVALIDATE = new DefaultRedisScript<>("""
            redis.call('INCR', KEYS[2])
            return redis.call('DEL', KEYS[1])
            """, Long.class);
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final TransactionTemplate transactions;

    public FlashSaleOutboxJob(JdbcTemplate jdbc, StringRedisTemplate redis, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.transactions = transactions;
    }

    @Scheduled(fixedDelayString = "${app.flash-sale.outbox-delay-ms:5000}")
    public void process() {
        try {
            transactions.executeWithoutResult(status -> {
                List<Long> ids = jdbc.queryForList("""
                        select id from flash_sale_outbox where processed_at is null
                        order by id limit 100 for update skip locked
                        """, Long.class);
                if (ids.isEmpty()) return;
                // Thử lại sau khi lỗi an toàn: tăng version và xóa cache có thể thực hiện nhiều lần.
                redis.execute(INVALIDATE, List.of("flash:current", "flash:version"));
                jdbc.batchUpdate("update flash_sale_outbox set processed_at = now() where id = ?",
                        ids, ids.size(), (statement, id) -> statement.setLong(1, id));
            });
        } catch (Exception ex) {
            log.warn("Không thể đồng bộ sự kiện flash sale với Redis: {}", ex.getMessage());
        }
    }
}
