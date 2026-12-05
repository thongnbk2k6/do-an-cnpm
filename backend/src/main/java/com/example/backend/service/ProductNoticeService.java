package com.example.backend.service;

import com.example.backend.dto.crm.ProductNoticeResponse;
import com.example.backend.entity.*;
import com.example.backend.event.ProductChangedEvent;
import com.example.backend.repository.*;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Thông báo sản phẩm cho người theo dõi. Hệ thống KHÔNG tự gửi:
 *   1. Admin sửa sản phẩm → ProductChangedEvent → onProductChanged() tạo / gộp đề xuất PENDING_APPROVAL
 *      (giảm giá ≥ ngưỡng so với giá lúc theo dõi, có hàng lại, đổi thông tin; chỉ khi có người theo dõi).
 *   2. Staff có quyền CRM_MARKETING bấm "Gửi cho tất cả" → send(): email cho TOÀN BỘ người đang theo dõi,
 *      một lần; ghi product_notice_deliveries + audit_logs. Hoặc "Bỏ qua" → dismiss().
 */
@Service
public class ProductNoticeService {
    private static final Logger log = LoggerFactory.getLogger(ProductNoticeService.class);
    static final String TEMPLATE = "email/product-notice";

    private final ProductNoticeRepository notices;
    private final ProductWatchRepository watches;
    private final ProductNoticeDeliveryRepository deliveries;
    private final ProductRepository products;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final EmailOutboxService emails;
    private final EmailRenderer renderer;
    private final JsonMapper jsonMapper;
    private final double priceDropPercent;
    private final String publicUrl;

    public ProductNoticeService(ProductNoticeRepository notices, ProductWatchRepository watches,
                                ProductNoticeDeliveryRepository deliveries, ProductRepository products,
                                UserRepository users, AuditLogRepository audit, EmailOutboxService emails,
                                EmailRenderer renderer, JsonMapper jsonMapper,
                                @Value("${app.crm.price-drop-percent:5}") double priceDropPercent,
                                @Value("${app.mail.public-url}") String publicUrl) {
        this.notices = notices;
        this.watches = watches;
        this.deliveries = deliveries;
        this.products = products;
        this.users = users;
        this.audit = audit;
        this.emails = emails;
        this.renderer = renderer;
        this.jsonMapper = jsonMapper;
        this.priceDropPercent = priceDropPercent;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    // =================================================================== 1. tạo đề xuất

    /**
     * Chạy SAU KHI việc sửa sản phẩm đã commit, trong transaction riêng:
     * admin luôn lưu được sản phẩm, kể cả khi phần CRM lỗi.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onProductChanged(ProductChangedEvent e) {
        try {
            Instant now = Instant.now();
            if (e.priceChanged()) handlePrice(e.productId(), e.oldPrice(), e.newPrice(), now);
            if (e.stockChanged()) handleStock(e.productId(), e.oldStock(), e.newStock(), now);
            if (e.infoChanged()) handleInfo(e.productId(), e.infoChanges(), now);
        } catch (RuntimeException ex) {
            log.warn("Could not create product notice for {}: {}", e.productId(), ex.getMessage());
        }
    }

    private void handlePrice(UUID productId, long oldPrice, long newPrice, Instant now) {
        Optional<ProductNotice> pending = pending(productId, NoticeType.PRICE_DROP);
        // newPrice ≤ watchedPrice × (1 − p)  ⇔  watchedPrice ≥ newPrice ÷ (1 − p). Vd 5%: giá mới 950k cần giá theo dõi ≥ 1tr.
        long minWatchedPrice = (long) Math.ceil(newPrice / (1 - priceDropPercent / 100.0));
        // Giá giảm: kiểm tra ngưỡng. Giá tăng: chỉ cần xem đề xuất đang chờ còn hợp lệ không.
        boolean qualifies = (newPrice < oldPrice || pending.isPresent())
                && watches.anyWatcherWatchedAtLeast(productId, minWatchedPrice);
        if (qualifies) {
            long base = pending.map(ProductNotice::getOldPrice).orElse(oldPrice);
            String summary = "Giá " + vnd(base) + " → " + vnd(newPrice) + " (−" + percent(base, newPrice) + "%)";
            if (pending.isPresent()) pending.get().mergePrice(newPrice, summary, now);
            else notices.save(ProductNotice.priceDrop(productId, oldPrice, newPrice, summary, now));
        } else {
            pending.ifPresent(n -> n.dismiss(null,
                    "Hệ thống: giá " + vnd(newPrice) + " không còn giảm đủ " + (int) priceDropPercent + "%", now));
        }
    }

    private void handleStock(UUID productId, int oldStock, int newStock, Instant now) {
        Optional<ProductNotice> pending = pending(productId, NoticeType.RESTOCK);
        if (newStock <= 0) {
            pending.ifPresent(n -> n.dismiss(null, "Hệ thống: sản phẩm đã hết hàng lại", now));
            return;
        }
        String summary = "Có hàng trở lại: còn " + newStock + " sản phẩm";
        if (pending.isPresent()) {
            pending.get().mergeStock(newStock, summary, now);
        } else if (oldStock <= 0 && hasWatchers(productId)) {
            notices.save(ProductNotice.restock(productId, oldStock, newStock, summary, now));
        }
    }

    private void handleInfo(UUID productId, List<String> changes, Instant now) {
        if (!hasWatchers(productId)) return;
        Optional<ProductNotice> pending = pending(productId, NoticeType.INFO_UPDATE);
        if (pending.isPresent()) changes.forEach(c -> pending.get().mergeInfo(c, now));
        else notices.save(ProductNotice.infoUpdate(productId, String.join("; ", changes), now));
    }

    // =================================================================== 2. staff quyết định

    /** Gửi email cho TOÀN BỘ người đang theo dõi, một lần. Ghi log ai gửi, lúc nào, bao nhiêu người. */
    @Transactional
    public ProductNoticeResponse send(UUID noticeId, UUID staffId, String message) {
        ProductNotice notice = notices.findForUpdate(noticeId)   // khoá: hai người bấm cùng lúc chỉ một người gửi
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thông báo"));
        requirePending(notice);
        Product product = products.findById(notice.getProductId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Sản phẩm không còn tồn tại"));
        List<ProductWatch> recipients = watches.findByProductIdAndUnwatchedAtIsNullOrderByWatchedAtAsc(product.getId());
        if (recipients.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không còn ai theo dõi sản phẩm này");
        }
        Map<UUID, User> people = users.findAllById(recipients.stream().map(ProductWatch::getCustomerId).toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));

        Instant now = Instant.now();
        String subject = subject(notice, product);
        int sent = 0;
        for (ProductWatch w : recipients) {
            User u = people.get(w.getCustomerId());
            if (u == null) continue;
            Optional<UUID> emailId = emails.enqueue(u.getId(), u.getEmail(), "PRODUCT_NOTICE", TEMPLATE, subject,
                    payload(notice, product, u.getFullName(), w.getWatchedPrice(), message),
                    "notice:" + notice.getId() + ":" + u.getId(), null);
            deliveries.save(new ProductNoticeDelivery(notice.getId(), u.getId(), emailId.orElse(null), now));
            sent++;
        }
        notice.markSent(staffId, message, sent, now);
        audit.save(new AuditLog(users.getReferenceById(staffId), "PRODUCT_NOTICE_SENT", "PRODUCT_NOTICE",
                notice.getId().toString()));
        return toResponse(notice, product, 0, staffName(staffId));
    }

    @Transactional
    public ProductNoticeResponse dismiss(UUID noticeId, UUID staffId, String note) {
        ProductNotice notice = notices.findForUpdate(noticeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thông báo"));
        requirePending(notice);
        notice.dismiss(staffId, note, Instant.now());
        audit.save(new AuditLog(users.getReferenceById(staffId), "PRODUCT_NOTICE_DISMISSED", "PRODUCT_NOTICE",
                notice.getId().toString()));
        Product product = products.findById(notice.getProductId()).orElse(null);
        return toResponse(notice, product, watcherCount(notice.getProductId()), staffName(staffId));
    }

    /** Xem trước email (dùng tên khách theo dõi sớm nhất, hoặc tên mẫu). */
    @Transactional(readOnly = true)
    public String preview(UUID noticeId, String message) {
        ProductNotice notice = notices.findById(noticeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thông báo"));
        Product product = products.findById(notice.getProductId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Sản phẩm không còn tồn tại"));
        List<ProductWatch> list = watches.findByProductIdAndUnwatchedAtIsNullOrderByWatchedAtAsc(product.getId());
        String name = list.isEmpty() ? "Quý khách"
                : users.findById(list.getFirst().getCustomerId()).map(User::getFullName).orElse("Quý khách");
        long watchedPrice = list.isEmpty() ? product.getPrice() : list.getFirst().getWatchedPrice();
        return renderer.render(TEMPLATE, jsonMapper.writeValueAsString(payload(notice, product, name, watchedPrice, message)));
    }

    // =================================================================== 3. danh sách

    @Transactional(readOnly = true)
    public List<ProductNoticeResponse> list(NoticeStatus status, int limit) {
        PageRequest page = PageRequest.of(0, Math.clamp(limit, 1, 200));
        List<ProductNotice> rows = status == null ? notices.findAllByOrderByCreatedAtDesc(page)
                : notices.findByStatusOrderByCreatedAtDesc(status, page);
        Set<UUID> productIds = rows.stream().map(ProductNotice::getProductId).collect(Collectors.toSet());
        Map<UUID, Product> byId = products.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        Map<UUID, Long> watchers = productIds.isEmpty() ? Map.of() : watches.countActiveByProduct(productIds).stream()
                .collect(Collectors.toMap(ProductWatchRepository.WatcherCount::getProductId,
                        ProductWatchRepository.WatcherCount::getTotal));
        Map<UUID, String> deciders = users.findAllById(rows.stream().map(ProductNotice::getDecidedBy)
                        .filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, User::getFullName));
        return rows.stream().map(n -> toResponse(n, byId.get(n.getProductId()),
                watchers.getOrDefault(n.getProductId(), 0L),
                n.getDecidedBy() == null ? null : deciders.get(n.getDecidedBy()))).toList();
    }

    @Transactional(readOnly = true)
    public long pendingCount() {
        return notices.countByStatus(NoticeStatus.PENDING_APPROVAL);
    }

    // =================================================================== helper

    private Optional<ProductNotice> pending(UUID productId, NoticeType type) {
        return notices.findByProductIdAndTypeAndStatus(productId, type, NoticeStatus.PENDING_APPROVAL);
    }

    private boolean hasWatchers(UUID productId) {
        return watches.countByProductIdAndUnwatchedAtIsNull(productId) > 0;
    }

    private long watcherCount(UUID productId) {
        return watches.countByProductIdAndUnwatchedAtIsNull(productId);
    }

    private static void requirePending(ProductNotice n) {
        if (n.getStatus() != NoticeStatus.PENDING_APPROVAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Thông báo đã được xử lý (" + n.getStatus() + ")");
        }
    }

    private String staffName(UUID staffId) {
        return users.findById(staffId).map(User::getFullName).orElse(null);
    }

    private static String subject(ProductNotice n, Product p) {
        return switch (n.getType()) {
            case PRICE_DROP -> "[Smart PC] " + p.getName() + " vừa giảm giá còn " + vnd(p.getPrice());
            case RESTOCK -> "[Smart PC] " + p.getName() + " đã có hàng trở lại";
            case INFO_UPDATE -> "[Smart PC] Cập nhật mới về " + p.getName();
        };
    }

    private Map<String, Object> payload(ProductNotice n, Product p, String customerName, long watchedPrice, String message) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", customerName);
        m.put("type", n.getType().name());
        m.put("headline", switch (n.getType()) {
            case PRICE_DROP -> "Sản phẩm bạn theo dõi vừa giảm giá";
            case RESTOCK -> "Sản phẩm bạn theo dõi đã có hàng trở lại";
            case INFO_UPDATE -> "Sản phẩm bạn theo dõi vừa được cập nhật";
        });
        m.put("productName", p.getName());
        m.put("productUrl", publicUrl + "/products/" + p.getId());
        m.put("imageUrl", absolute(p.getImageUrl()));
        m.put("price", vnd(p.getPrice()));
        m.put("watchedPrice", vnd(watchedPrice));
        m.put("dropPercent", watchedPrice > p.getPrice() ? percent(watchedPrice, p.getPrice()) : 0);
        m.put("stock", p.getQuantity());
        m.put("changes", n.getSummary());
        m.put("message", message == null || message.isBlank() ? null : message.strip());
        m.put("manageUrl", publicUrl + "/account/watches");
        return m;
    }

    private ProductNoticeResponse toResponse(ProductNotice n, Product p, long watcherCount, String decidedByName) {
        return new ProductNoticeResponse(n.getId(), n.getType(), n.getStatus(), n.getProductId(),
                p == null ? "(sản phẩm đã xoá)" : p.getName(), p == null ? null : p.getImageUrl(),
                p == null ? 0 : p.getPrice(), n.getOldPrice(), n.getNewPrice(), n.getOldStock(), n.getNewStock(),
                n.getSummary(), n.getMessage(), watcherCount, n.getRecipientCount(), decidedByName,
                n.getDecidedAt(), n.getDecisionNote(), n.getCreatedAt(), n.getUpdatedAt());
    }

    private String absolute(String url) {
        if (url == null || url.isBlank()) return null;
        return url.startsWith("http") ? url : publicUrl + (url.startsWith("/") ? url : "/" + url);
    }

    static String vnd(long amount) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount) + "đ";
    }

    private static long percent(long from, long to) {
        return from <= 0 ? 0 : Math.round((from - to) * 100.0 / from);
    }
}
