package com.example.backend.service;

import com.example.backend.dto.product.FlashSaleInfo;
import com.example.backend.entity.FlashSale;
import com.example.backend.entity.FlashSaleItem;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Product;
import com.example.backend.repository.FlashSaleItemRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nơi duy nhất quyết định giá bán của sản phẩm: giá sale nếu đang có flash sale còn suất, ngược lại giá thường.
 * Giá được tính tại thời điểm gọi (now), không sửa products.price, nên hết giờ sale mọi nơi tự về giá thường.
 *
 * Quy tắc cho một dòng giỏ hàng / đơn hàng (số lượng q, khách c):
 *   áp giá sale ⇔ sản phẩm thuộc chiến dịch đang diễn ra, q ≤ số suất còn lại và (đã mua của c) + q ≤ giới hạn mỗi khách.
 * Không đạt thì cả dòng tính giá thường, kèm lý do (SOLD_OUT / LIMIT_REACHED) để giao diện hiển thị.
 * Checkout gọi lại hàm này sau khi đã khóa dòng sản phẩm và khách hàng, nên số suất đếm được là chính xác.
 */
@Service
public class PricingService {
    /** Đơn ở các trạng thái này trả lại suất sale (cùng với đơn SePay quá hạn giữ chỗ). */
    /** Đơn ở các trạng thái này không còn giữ suất sale; REFUND_PENDING đã trả hàng về kho nên trả suất luôn. */
    static final Set<OrderStatus> RELEASED_STATUSES =
            EnumSet.of(OrderStatus.CANCELLED, OrderStatus.REFUND_PENDING, OrderStatus.REFUNDED);

    private final FlashSaleItemRepository items;

    public PricingService(FlashSaleItemRepository items) {
        this.items = items;
    }

    /** Một dòng cần báo giá. */
    public record Line(Product product, int quantity) {}

    /** Kết quả báo giá: unitPrice là giá thực tính; item khác null khi dòng dùng suất sale. */
    public record LineQuote(long unitPrice, FlashSaleItem item, FlashSaleInfo flashSale) {
        public boolean onSale() { return item != null; }
    }

    /**
     * Thông tin flash sale để hiển thị (danh sách, chi tiết sản phẩm), không gắn với khách nào:
     * applied khi còn suất, SOLD_OUT khi đã hết. Sản phẩm không có sale thì không có trong map.
     */
    @Transactional(readOnly = true)
    public Map<UUID, FlashSaleInfo> flashSales(Collection<Product> products, Instant now) {
        Map<UUID, FlashSaleItem> live = liveItems(products, now);
        if (live.isEmpty()) return Map.of();
        Map<UUID, Long> used = toMap(items.sumUsed(itemIds(live), RELEASED_STATUSES, now));
        Map<UUID, FlashSaleInfo> result = new HashMap<>();
        for (Product product : products) {
            FlashSaleItem item = live.get(product.getId());
            if (item == null) continue;
            int remaining = remaining(item, used);
            result.put(product.getId(), info(item, product, remaining, remaining > 0 ? null : FlashSaleInfo.SOLD_OUT));
        }
        return result;
    }

    /** Báo giá từng dòng cho một khách (giỏ hàng, checkout). customerId null = khách chưa đăng nhập. */
    @Transactional(readOnly = true)
    public List<LineQuote> quote(List<Line> lines, UUID customerId, Instant now) {
        Map<UUID, FlashSaleItem> live = liveItems(lines.stream().map(Line::product).toList(), now);
        Map<UUID, Long> used = live.isEmpty() ? Map.of() : toMap(items.sumUsed(itemIds(live), RELEASED_STATUSES, now));
        Map<UUID, Long> bought = live.isEmpty() || customerId == null ? Map.of()
                : toMap(items.sumUsedByCustomer(itemIds(live), customerId, RELEASED_STATUSES, now));
        List<LineQuote> result = new ArrayList<>(lines.size());
        for (Line line : lines) {
            Product product = line.product();
            FlashSaleItem item = live.get(product.getId());
            if (item == null) {
                result.add(new LineQuote(product.getPrice(), null, null));
                continue;
            }
            int remaining = remaining(item, used);
            long alreadyBought = bought.getOrDefault(item.getId(), 0L);
            String reason = line.quantity() > remaining ? FlashSaleInfo.SOLD_OUT
                    : alreadyBought + line.quantity() > item.getPerCustomerLimit() ? FlashSaleInfo.LIMIT_REACHED
                    : null;
            FlashSaleInfo info = info(item, product, remaining, reason);
            result.add(reason == null
                    ? new LineQuote(item.getSalePrice(), item, info)
                    : new LineQuote(product.getPrice(), null, info));
        }
        return result;
    }

    /** Suất sale đang hiệu lực theo productId. Bỏ qua suất có giá sale không thấp hơn giá thường (không bao giờ bán đắt hơn). */
    private Map<UUID, FlashSaleItem> liveItems(Collection<Product> products, Instant now) {
        if (products.isEmpty()) return Map.of();
        Map<UUID, Product> byId = products.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity(), (a, b) -> a));
        return items.findLiveByProductIds(byId.keySet(), now).stream()
                .filter(i -> i.getSalePrice() < byId.get(i.getProduct().getId()).getPrice())
                .collect(Collectors.toMap(i -> i.getProduct().getId(), Function.identity(), (a, b) -> a));
    }

    private static List<UUID> itemIds(Map<UUID, FlashSaleItem> live) {
        return live.values().stream().map(FlashSaleItem::getId).toList();
    }

    private static Map<UUID, Long> toMap(List<FlashSaleItemRepository.UsedQuantity> rows) {
        Map<UUID, Long> map = new HashMap<>();
        for (var row : rows) map.put(row.getItemId(), row.getQuantity());
        return map;
    }

    private static int remaining(FlashSaleItem item, Map<UUID, Long> used) {
        return (int) Math.max(0L, item.getQuota() - used.getOrDefault(item.getId(), 0L));
    }

    private static FlashSaleInfo info(FlashSaleItem item, Product product, int remaining, String reason) {
        FlashSale sale = item.getFlashSale();
        long original = product.getPrice();
        int percent = original <= 0 ? 0 : (int) Math.round((original - item.getSalePrice()) * 100.0 / original);
        return new FlashSaleInfo(sale.getId(), item.getId(), sale.getName(), sale.getBadgeText(),
                item.getSalePrice(), original, percent, item.getQuota(), item.getQuota() - remaining, remaining,
                item.getPerCustomerLimit(), sale.getEndsAt(), reason);
    }
}
