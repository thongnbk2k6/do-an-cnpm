package com.example.backend.service;

import com.example.backend.dto.flashsale.CurrentFlashSaleResponse;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

/** Cache ngắn cho trang chiến dịch. PostgreSQL vẫn quyết định giá khi đặt hàng. */
@Service
public class FlashSaleCache {
    private static final Logger log = LoggerFactory.getLogger(FlashSaleCache.class);
    private static final String CURRENT = "flash:current";
    private static final String VERSION = "flash:version";
    private static final DefaultRedisScript<Long> STORE = new DefaultRedisScript<>("""
            if (redis.call('GET', KEYS[2]) or '0') ~= ARGV[1] then return 0 end
            redis.call('SET', KEYS[1], ARGV[2], 'EX', 10)
            return 1
            """, Long.class);
    private static final DefaultRedisScript<Long> INVALIDATE = new DefaultRedisScript<>("""
            redis.call('INCR', KEYS[2])
            return redis.call('DEL', KEYS[1])
            """, Long.class);
    private final StringRedisTemplate redis;
    private final JsonMapper json;
    private final boolean redisEnabled;

    public FlashSaleCache(StringRedisTemplate redis, JsonMapper json,
                          @Value("${app.flash-sale.redis-enabled}") boolean redisEnabled) {
        this.redis = redis;
        this.json = json;
        this.redisEnabled = redisEnabled;
    }

    public Optional<CurrentFlashSaleResponse> get(Instant now) {
        if (!redisEnabled) return Optional.empty();
        try {
            String value = redis.opsForValue().get(CURRENT);
            if (value == null) return Optional.empty();
            var sale = json.readValue(value, CurrentFlashSaleResponse.class);
            return !now.isBefore(sale.startsAt()) && now.isBefore(sale.endsAt())
                    ? Optional.of(sale) : Optional.empty();
        } catch (Exception ex) {
            log.warn("Không đọc được cache flash sale: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public String version() {
        if (!redisEnabled) return null;
        try {
            String value = redis.opsForValue().get(VERSION);
            return value == null ? "0" : value;
        } catch (Exception ex) {
            log.warn("Không đọc được phiên bản cache flash sale: {}", ex.getMessage());
            return null;
        }
    }

    public void put(String version, CurrentFlashSaleResponse sale) {
        if (version == null) return;
        try {
            redis.execute(STORE, List.of(CURRENT, VERSION), version, json.writeValueAsString(sale));
        } catch (Exception ex) {
            log.warn("Không ghi được cache flash sale: {}", ex.getMessage());
        }
    }

    public void invalidateAfterCommit() {
        if (!redisEnabled) return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            invalidate();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { invalidate(); }
        });
    }

    private void invalidate() {
        try {
            redis.execute(INVALIDATE, List.of(CURRENT, VERSION));
        } catch (Exception ex) {
            log.warn("Không xóa được cache flash sale: {}", ex.getMessage());
        }
    }
}
