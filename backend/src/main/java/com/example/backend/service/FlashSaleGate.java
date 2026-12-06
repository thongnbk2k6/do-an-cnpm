package com.example.backend.service;

import com.example.backend.repository.FlashSaleItemRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Redis giữ tạm các checkout đang xử lý. PostgreSQL vẫn báo giá và quyết định cuối cùng. */
@Service
public class FlashSaleGate {
    private static final Logger log = LoggerFactory.getLogger(FlashSaleGate.class);
    private final StringRedisTemplate redis;
    private final PricingService pricing;
    private final FlashSaleItemRepository items;
    private final boolean redisEnabled;
    private final DefaultRedisScript<Long> reserve = script("redis/flash_reserve.lua");
    private final DefaultRedisScript<Long> release = script("redis/flash_release.lua");

    public FlashSaleGate(StringRedisTemplate redis, PricingService pricing, FlashSaleItemRepository items,
                         @Value("${app.flash-sale.redis-enabled}") boolean redisEnabled) {
        this.redis = redis;
        this.pricing = pricing;
        this.items = items;
        this.redisEnabled = redisEnabled;
    }

    private static DefaultRedisScript<Long> script(String path) {
        var result = new DefaultRedisScript<Long>();
        result.setLocation(new ClassPathResource(path));
        result.setResultType(Long.class);
        return result;
    }

    /** Không từ chối đơn chỉ dựa vào Redis vì dữ liệu sale có thể đã thay đổi. */
    public void tryReserve(UUID customerId, List<PricingService.Line> lines, Instant now) {
        if (!redisEnabled || !TransactionSynchronizationManager.isSynchronizationActive()) return;
        try {
            var quotes = pricing.quote(lines, customerId, now);
            var saleIds = quotes.stream().filter(PricingService.LineQuote::onSale)
                    .map(q -> q.item().getId()).toList();
            if (saleIds.isEmpty()) return;
            Map<UUID, Long> bought = items.sumUsedByCustomer(saleIds, customerId, PricingService.RELEASED_STATUSES, now)
                    .stream().collect(Collectors.toMap(FlashSaleItemRepository.UsedQuantity::getItemId,
                            FlashSaleItemRepository.UsedQuantity::getQuantity));
            String lease = "flash:lease:" + UUID.randomUUID();
            var keys = new ArrayList<String>();
            var args = new ArrayList<String>();
            keys.add(lease);
            args.add(customerId.toString());
            args.add("60");
            for (int i = 0; i < lines.size(); i++) {
                var quote = quotes.get(i);
                if (!quote.onSale()) continue;
                var info = quote.flashSale();
                keys.add("flash:held:" + quote.item().getId());
                args.add(Integer.toString(info.remaining()));
                args.add(Long.toString(bought.getOrDefault(quote.item().getId(), 0L)));
                args.add(Integer.toString(info.perCustomerLimit()));
                args.add(Integer.toString(lines.get(i).quantity()));
            }
            Long result = redis.execute(reserve, keys, args.toArray(String[]::new));
            if (Long.valueOf(1).equals(result)) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCompletion(int status) { release(lease); }
                });
            }
        } catch (Exception ex) {
            log.warn("Không thể giữ suất tạm trong Redis: {}", ex.getMessage());
        }
    }

    private void release(String lease) {
        try {
            redis.execute(release, List.of(lease));
        } catch (Exception ex) {
            log.warn("Không thể trả suất tạm trong Redis: {}", ex.getMessage());
        }
    }
}
