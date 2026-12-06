package com.example.backend.service;

import com.example.backend.dto.crm.*;
import com.example.backend.entity.*;
import com.example.backend.event.ProductChangedEvent;
import com.example.backend.repository.*;
import com.example.backend.service.RecommendationEngine.Candidate;
import com.example.backend.service.RecommendationEngine.Verdict;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.IsoFields;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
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
 * Chiến dịch email gợi ý (giai đoạn 5). Hệ thống KHÔNG tự gửi:
 *   1. Tạo / cập nhật chiến dịch đang chờ:
 *      ① PRICE_DROP_INTEREST – ngay khi admin giảm giá ≥ ngưỡng (ProductChangedEvent);
 *      ② ABANDONED_CART và ③ ENGAGED_DIGEST – job 9h sáng hoặc nút "Quét ngay" (generate()).
 *      Mỗi khách đi qua RecommendationEngine; bị chặn thì ghi lý do để staff thấy.
 *   2. Staff có quyền CRM_MARKETING bấm "Gửi tất cả" → send(): kiểm tra lại bộ lọc, xếp email cho mọi
 *      khách còn đủ điều kiện, ghi audit_logs. Hoặc "Bỏ qua" → dismiss().
 */
@Service
public class CampaignService {
    private static final Logger log = LoggerFactory.getLogger(CampaignService.class);
    static final String TEMPLATE = "email/recommendation";
    private static final int CART_MAX_PRODUCTS = 10;
    private static final int DIGEST_CANDIDATES = 10;   // lấy dư để còn đủ sau khi lọc đã mua / hết hàng

    private final MarketingCampaignRepository campaigns;
    private final CampaignRecipientRepository recipients;
    private final MarketingQueryRepository queries;
    private final RecommendationEngine engine;
    private final ProductRepository products;
    private final PricingService pricing;
    private final UserRepository users;
    private final AuditLogRepository audit;
    private final EmailOutboxService emails;
    private final EmailOutboxRepository outbox;
    private final EmailRenderer renderer;
    private final JsonMapper jsonMapper;
    private final UnsubscribeTokens tokens;
    private final double priceDropPercent;
    private final BigDecimal minScore;
    private final Duration abandonedAfter;
    private final int digestSize;
    private final ZoneId zone;
    private final String publicUrl;
    private final String apiUrl;

    public CampaignService(MarketingCampaignRepository campaigns, CampaignRecipientRepository recipients,
                           MarketingQueryRepository queries, RecommendationEngine engine,
                           ProductRepository products, PricingService pricing, UserRepository users, AuditLogRepository audit,
                           EmailOutboxService emails, EmailOutboxRepository outbox, EmailRenderer renderer,
                           JsonMapper jsonMapper, UnsubscribeTokens tokens,
                           @Value("${app.crm.price-drop-percent:5}") double priceDropPercent,
                           @Value("${app.marketing.min-interest-score:5}") BigDecimal minScore,
                           @Value("${app.marketing.abandoned-cart-after:PT24H}") Duration abandonedAfter,
                           @Value("${app.marketing.digest-size:3}") int digestSize,
                           @Value("${app.crm.zone:Asia/Ho_Chi_Minh}") String zone,
                           @Value("${app.mail.public-url}") String publicUrl,
                           @Value("${app.marketing.api-url}") String apiUrl) {
        this.campaigns = campaigns;
        this.recipients = recipients;
        this.queries = queries;
        this.engine = engine;
        this.products = products;
        this.pricing = pricing;
        this.users = users;
        this.audit = audit;
        this.emails = emails;
        this.outbox = outbox;
        this.renderer = renderer;
        this.jsonMapper = jsonMapper;
        this.tokens = tokens;
        this.priceDropPercent = priceDropPercent;
        this.minScore = minScore;
        this.abandonedAfter = abandonedAfter;
        this.digestSize = digestSize;
        this.zone = ZoneId.of(zone);
        this.publicUrl = publicUrl.replaceAll("/+$", "");
        this.apiUrl = apiUrl.replaceAll("/+$", "");
    }

    // =================================================================== 1. tạo chiến dịch

    /** ① Chạy sau khi việc sửa giá đã commit, transaction riêng: lỗi CRM không làm hỏng việc lưu sản phẩm. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onProductChanged(ProductChangedEvent e) {
        if (!e.priceChanged()) return;
        try {
            handlePriceDrop(e.productId(), e.oldPrice(), e.newPrice(), Instant.now());
        } catch (RuntimeException ex) {
            log.warn("Could not build price-drop campaign for {}: {}", e.productId(), ex.getMessage());
        }
    }

    /** ② + ③ (+ cập nhật chiến dịch giảm giá đang chờ). Job 9h sáng và nút "Quét ngay" gọi hàm này. */
    @Transactional
    public List<CampaignResponse> generate() {
        Instant now = Instant.now();
        scanAbandonedCarts(now);
        scanEngagedLeads(now);
        for (MarketingCampaign c : campaigns.findByTriggerAndStatus(CampaignTrigger.PRICE_DROP_INTEREST,
                NoticeStatus.PENDING_APPROVAL)) {
            products.findById(c.getProductId())
                    .ifPresent(p -> handlePriceDrop(p.getId(), c.getOldPrice(), p.getPrice(), now));
        }
        return list(NoticeStatus.PENDING_APPROVAL, 50);
    }

    private void handlePriceDrop(UUID productId, long oldPrice, long newPrice, Instant now) {
        Optional<MarketingCampaign> pending = campaigns.findByTriggerAndProductIdAndStatus(
                CampaignTrigger.PRICE_DROP_INTEREST, productId, NoticeStatus.PENDING_APPROVAL);
        // Mốc so sánh = giá trước lần giảm đầu tiên (giảm nhiều lần liên tiếp được gộp vào một chiến dịch).
        long base = pending.map(MarketingCampaign::getOldPrice).orElse(oldPrice);
        boolean dropped = newPrice <= Math.floor(base * (1 - priceDropPercent / 100.0));
        if (!dropped) {
            pending.ifPresent(c -> c.dismiss(null, "Hệ thống: giá " + vnd(newPrice) + " không còn giảm đủ "
                    + (int) priceDropPercent + "%", now));
            return;
        }
        String summary = "Giá " + vnd(base) + " → " + vnd(newPrice) + " (−" + percent(base, newPrice) + "%)";
        List<Candidate> candidates = queries.interestedNonWatchers(productId, minScore).stream()
                .map(id -> new Candidate(id, List.of(productId), "rec:drop:" + productId + ":" + newPrice + ":" + id))
                .toList();
        upsert(CampaignTrigger.PRICE_DROP_INTEREST, pending,
                () -> MarketingCampaign.priceDrop(productId, base, newPrice, summary, now),
                summary, newPrice, candidates, 1, now);
    }

    private void scanAbandonedCarts(Instant now) {
        Map<UUID, List<MarketingQueryRepository.CartLine>> carts = queries.abandonedCartLines(now.minus(abandonedAfter))
                .stream().collect(Collectors.groupingBy(MarketingQueryRepository.CartLine::getCustomerId,
                        LinkedHashMap::new, Collectors.toList()));
        // Khoá chống trùng gắn với lần thêm giỏ cuối: giỏ không đổi thì chỉ nhắc một lần; thêm món mới thì được nhắc lại.
        List<Candidate> candidates = carts.entrySet().stream()
                .map(e -> new Candidate(e.getKey(),
                        e.getValue().stream().map(MarketingQueryRepository.CartLine::getProductId).toList(),
                        "rec:cart:" + e.getKey() + ":" + e.getValue().getFirst().getLastAddedAt().getEpochSecond()))
                .toList();
        String summary = candidates.size() + " khách có giỏ hàng không thay đổi quá " + human(abandonedAfter)
                + " mà chưa đặt hàng";
        upsert(CampaignTrigger.ABANDONED_CART, pendingScan(CampaignTrigger.ABANDONED_CART),
                () -> MarketingCampaign.scan(CampaignTrigger.ABANDONED_CART, summary, now),
                summary, null, candidates, CART_MAX_PRODUCTS, now);
    }

    private void scanEngagedLeads(Instant now) {
        List<UUID> leads = queries.engagedLeads();
        Map<UUID, List<UUID>> tops = leads.isEmpty() ? Map.of() : queries.topInterests(leads, DIGEST_CANDIDATES)
                .stream().collect(Collectors.groupingBy(MarketingQueryRepository.CustomerProduct::getCustomerId,
                        LinkedHashMap::new,
                        Collectors.mapping(MarketingQueryRepository.CustomerProduct::getProductId, Collectors.toList())));
        ZonedDateTime local = now.atZone(zone);
        String week = local.get(IsoFields.WEEK_BASED_YEAR) + "-W" + local.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        List<Candidate> candidates = tops.entrySet().stream()
                .map(e -> new Candidate(e.getKey(), e.getValue(), "rec:digest:" + e.getKey() + ":" + week))
                .toList();
        String summary = candidates.size() + " lead nóng chưa mua hàng: gợi ý top " + digestSize
                + " sản phẩm quan tâm nhất còn hàng";
        upsert(CampaignTrigger.ENGAGED_DIGEST, pendingScan(CampaignTrigger.ENGAGED_DIGEST),
                () -> MarketingCampaign.scan(CampaignTrigger.ENGAGED_DIGEST, summary, now),
                summary, null, candidates, digestSize, now);
    }

    /**
     * Ghi kết quả lọc vào chiến dịch đang chờ (danh sách khách ghi lại từ đầu), hoặc tạo chiến dịch mới.
     * Không có ai đủ điều kiện: không tạo mới; chiến dịch đang chờ thì hệ thống tự bỏ qua.
     */
    private void upsert(CampaignTrigger trigger, Optional<MarketingCampaign> pending, Supplier<MarketingCampaign> create,
                        String summary, Long newPrice, List<Candidate> candidates, int maxProducts, Instant now) {
        List<Verdict> verdicts = engine.evaluate(trigger, candidates, maxProducts, now);
        int eligible = (int) verdicts.stream().filter(Verdict::eligible).count();
        int suppressed = verdicts.size() - eligible;
        if (eligible == 0 && pending.isEmpty()) return;

        MarketingCampaign c = pending.orElseGet(() -> campaigns.save(create.get()));
        if (pending.isPresent()) recipients.deleteByCampaign(c.getId());
        recipients.saveAll(verdicts.stream().map(v -> toRecipient(c.getId(), v, now)).toList());
        c.refresh(summary, newPrice, eligible, suppressed, now);
        if (eligible == 0) c.dismiss(null, "Hệ thống: không còn khách đủ điều kiện nhận email", now);
    }

    private static CampaignRecipient toRecipient(UUID campaignId, Verdict v, Instant now) {
        Candidate c = v.candidate();
        if (v.eligible()) {
            return CampaignRecipient.eligible(campaignId, c.customerId(),
                    v.products().stream().map(Product::getId).toList(), c.dedupeKey(), now);
        }
        List<UUID> shown = v.products().isEmpty() ? c.productIds() : v.products().stream().map(Product::getId).toList();
        return CampaignRecipient.suppressed(campaignId, c.customerId(), shown, c.dedupeKey(), v.reason(), now);
    }

    private Optional<MarketingCampaign> pendingScan(CampaignTrigger trigger) {
        return campaigns.findByTriggerAndProductIdIsNullAndStatus(trigger, NoticeStatus.PENDING_APPROVAL);
    }

    // =================================================================== 2. staff quyết định

    /**
     * Gửi cho toàn bộ khách đủ điều kiện, một lần. Kiểm tra lại bộ lọc ngay lúc bấm vì từ lúc quét đến giờ
     * khách có thể đã hủy đăng ký, đã mua hoặc đã nhận email gợi ý khác. Ghi log ai gửi, lúc nào, bao nhiêu.
     */
    @Transactional
    public CampaignResponse send(UUID campaignId, UUID staffId, String message) {
        MarketingCampaign c = lockPending(campaignId);
        List<CampaignRecipient> targets = recipients.findByCampaignIdAndStatus(c.getId(), RecipientStatus.ELIGIBLE);
        if (targets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chiến dịch không còn khách đủ điều kiện");
        }
        Instant now = Instant.now();
        Map<UUID, CampaignRecipient> byCustomer = targets.stream()
                .collect(Collectors.toMap(CampaignRecipient::getCustomerId, Function.identity()));
        List<Verdict> verdicts = engine.evaluate(c.getTrigger(), targets.stream()
                .map(r -> new Candidate(r.getCustomerId(), r.productIdList(), r.getDedupeKey())).toList(),
                maxProducts(c.getTrigger()), now);
        Map<UUID, User> people = users.findAllById(byCustomer.keySet()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        int sent = 0;
        for (Verdict v : verdicts) {
            CampaignRecipient r = byCustomer.get(v.candidate().customerId());
            User u = people.get(r.getCustomerId());
            if (!v.eligible() || u == null) {
                r.suppress(v.eligible() ? SuppressReason.NOT_OPTED_IN : v.reason());
                continue;
            }
            Optional<UUID> emailId = emails.enqueue(u.getId(), u.getEmail(), RecommendationEngine.EMAIL_KIND, TEMPLATE,
                    subject(c, v.products()), payload(c, u.getId(), u.getFullName(), v.products(), message),
                    r.getDedupeKey(), null);
            if (emailId.isEmpty()) {
                r.suppress(SuppressReason.ALREADY_SENT);
                continue;
            }
            r.markSent(emailId.get(), v.products().stream().map(Product::getId).toList());
            sent++;
        }
        int suppressed = c.getSuppressedCount() + (targets.size() - sent);
        if (sent == 0) {
            c.refresh(c.getSummary(), null, 0, suppressed, now);
            c.dismiss(null, "Hệ thống: lúc bấm gửi không còn khách đủ điều kiện", now);
        } else {
            c.markSent(staffId, message, sent, suppressed, now);
        }
        // Staff đã bấm gửi nhưng bộ lọc chặn hết → log riêng để không nhầm là đã gửi.
        audit.save(new AuditLog(users.getReferenceById(staffId),
                sent == 0 ? "MARKETING_CAMPAIGN_SEND_EMPTY" : "MARKETING_CAMPAIGN_SENT", "MARKETING_CAMPAIGN",
                c.getId().toString()));
        return toResponse(c, productMap(c), staffName(c.getDecidedBy()));
    }

    @Transactional
    public CampaignResponse dismiss(UUID campaignId, UUID staffId, String note) {
        MarketingCampaign c = lockPending(campaignId);
        c.dismiss(staffId, note, Instant.now());
        audit.save(new AuditLog(users.getReferenceById(staffId), "MARKETING_CAMPAIGN_DISMISSED", "MARKETING_CAMPAIGN",
                c.getId().toString()));
        return toResponse(c, productMap(c), staffName(staffId));
    }

    /** HTML email (dùng khách đủ điều kiện đầu tiên làm mẫu). */
    @Transactional(readOnly = true)
    public String preview(UUID campaignId, String message) {
        MarketingCampaign c = campaigns.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chiến dịch"));
        List<CampaignRecipient> list = recipients.findByCampaignIdOrderByStatusAscCreatedAtAsc(c.getId());
        CampaignRecipient sample = list.stream().filter(r -> r.getStatus() != RecipientStatus.SUPPRESSED)
                .findFirst().orElse(list.isEmpty() ? null : list.getFirst());
        List<UUID> ids = sample != null ? sample.productIdList()
                : c.getProductId() == null ? List.of() : List.of(c.getProductId());
        Map<UUID, Product> byId = products.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<Product> items = ids.stream().map(byId::get).filter(Objects::nonNull).toList();
        UUID customerId = sample == null ? new UUID(0, 0) : sample.getCustomerId();
        String name = sample == null ? "Quý khách"
                : users.findById(customerId).map(User::getFullName).orElse("Quý khách");
        return renderer.render(TEMPLATE, jsonMapper.writeValueAsString(payload(c, customerId, name, items, message)));
    }

    // =================================================================== 3. danh sách

    @Transactional(readOnly = true)
    public List<CampaignResponse> list(NoticeStatus status, int limit) {
        PageRequest page = PageRequest.of(0, Math.clamp(limit, 1, 200));
        List<MarketingCampaign> rows = status == null ? campaigns.findAllByOrderByUpdatedAtDesc(page)
                : campaigns.findByStatusOrderByUpdatedAtDesc(status, page);
        Map<UUID, Product> byId = products.findAllById(rows.stream().map(MarketingCampaign::getProductId)
                        .filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        Map<UUID, String> deciders = users.findAllById(rows.stream().map(MarketingCampaign::getDecidedBy)
                        .filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::getId, User::getFullName));
        return rows.stream().map(c -> toResponse(c, byId,
                c.getDecidedBy() == null ? null : deciders.get(c.getDecidedBy()))).toList();
    }

    @Transactional(readOnly = true)
    public CampaignDetail detail(UUID campaignId) {
        MarketingCampaign c = campaigns.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chiến dịch"));
        List<CampaignRecipient> list = recipients.findByCampaignIdOrderByStatusAscCreatedAtAsc(c.getId());
        Map<UUID, User> people = users.findAllById(list.stream().map(CampaignRecipient::getCustomerId).toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        Map<UUID, Product> byId = products.findAllById(list.stream().flatMap(r -> r.productIdList().stream())
                        .collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        Map<UUID, EmailStatus> emailStatus = outbox.findAllById(list.stream().map(CampaignRecipient::getEmailId)
                        .filter(Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(EmailOutbox::getId, EmailOutbox::getStatus));
        var displayPrices = pricing.flashSales(byId.values(), Instant.now());
        List<CampaignRecipientRow> rows = list.stream().map(r -> {
            User u = people.get(r.getCustomerId());
            return new CampaignRecipientRow(r.getCustomerId(), u == null ? "(đã xoá)" : u.getFullName(),
                    u == null ? null : u.getEmail(), r.getStatus(), r.getSuppressReason(),
                    r.productIdList().stream().map(byId::get).filter(Objects::nonNull)
                            .map(p -> new CampaignRecipientRow.ProductBrief(p.getId(), p.getName(), effectivePrice(p, displayPrices),
                                    p.getImageUrl())).toList(),
                    r.getEmailId() == null ? null : emailStatus.get(r.getEmailId()));
        }).toList();
        return new CampaignDetail(toResponse(c, productMap(c), staffName(c.getDecidedBy())), rows);
    }

    @Transactional(readOnly = true)
    public long pendingCount() {
        return campaigns.countByStatus(NoticeStatus.PENDING_APPROVAL);
    }

    /** Hồ sơ 360°: email gợi ý + thông báo sản phẩm khách đã nhận. */
    @Transactional(readOnly = true)
    public List<MarketingEmailRow> customerEmails(UUID customerId, int limit) {
        return outbox.findByCustomerIdAndKindInOrderByCreatedAtDesc(customerId,
                        List.of(RecommendationEngine.EMAIL_KIND, "PRODUCT_NOTICE"), PageRequest.of(0, Math.clamp(limit, 1, 100)))
                .stream().map(e -> new MarketingEmailRow(e.getId(), e.getKind(), e.getSubject(), e.getStatus(),
                        e.getCreatedAt(), e.getSentAt())).toList();
    }

    // =================================================================== email

    private int maxProducts(CampaignTrigger t) {
        return switch (t) {
            case PRICE_DROP_INTEREST -> 1;
            case ABANDONED_CART -> CART_MAX_PRODUCTS;
            case ENGAGED_DIGEST -> digestSize;
        };
    }

    private String subject(MarketingCampaign c, List<Product> items) {
        var prices = pricing.flashSales(items, Instant.now());
        return switch (c.getTrigger()) {
            case PRICE_DROP_INTEREST -> items.isEmpty() ? "[Smart PC] Sản phẩm bạn quan tâm đang giảm giá"
                    : "[Smart PC] " + items.getFirst().getName() + " bạn quan tâm đang giảm còn " + vnd(effectivePrice(items.getFirst(), prices));
            case ABANDONED_CART -> "[Smart PC] Bạn còn " + items.size() + " sản phẩm trong giỏ hàng";
            case ENGAGED_DIGEST -> "[Smart PC] Gợi ý dành riêng cho bạn";
        };
    }

    private Map<String, Object> payload(MarketingCampaign c, UUID customerId, String name, List<Product> items,
                                        String message) {
        Map<String, Object> m = new HashMap<>();
        String token = tokens.issue(customerId);
        m.put("name", name);
        m.put("trigger", c.getTrigger().name());
        switch (c.getTrigger()) {
            case PRICE_DROP_INTEREST -> {
                m.put("headline", "Sản phẩm bạn quan tâm đang giảm giá");
                m.put("intro", "Bạn đã xem sản phẩm này gần đây. Giá vừa giảm, đây là lúc tốt để chốt đơn.");
                m.put("ctaLabel", "Xem sản phẩm");
                m.put("ctaUrl", items.isEmpty() ? publicUrl + "/products" : productUrl(items.getFirst()));
            }
            case ABANDONED_CART -> {
                m.put("headline", "Bạn còn sản phẩm trong giỏ hàng");
                m.put("intro", "Các sản phẩm bạn chọn vẫn đang chờ. Hoàn tất đơn trước khi hết hàng nhé.");
                m.put("ctaLabel", "Xem giỏ hàng");
                m.put("ctaUrl", publicUrl + "/cart");
            }
            case ENGAGED_DIGEST -> {
                m.put("headline", "Gợi ý dành riêng cho bạn");
                m.put("intro", "Dựa trên những sản phẩm bạn quan tâm gần đây, chúng tôi nghĩ bạn sẽ thích:");
                m.put("ctaLabel", "Khám phá thêm");
                m.put("ctaUrl", publicUrl + "/products");
            }
        }
        Long oldPrice = c.getTrigger() == CampaignTrigger.PRICE_DROP_INTEREST ? c.getOldPrice() : null;
        var prices = pricing.flashSales(items, Instant.now());
        m.put("products", items.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", p.getName());
            item.put("url", productUrl(p));
            item.put("imageUrl", absolute(p.getImageUrl()));
            var sale = prices.get(p.getId());
            long price = effectivePrice(p, prices);
            Long previous = sale != null && sale.applied() ? p.getPrice() : oldPrice;
            boolean cheaper = previous != null && previous > price;
            item.put("price", vnd(price));
            item.put("oldPrice", cheaper ? vnd(previous) : null);
            item.put("dropPercent", cheaper ? percent(previous, price) : null);
            item.put("saleEndsAt", sale != null && sale.applied()
                    ? java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM").withZone(zone).format(sale.endsAt())
                    : null);
            return item;
        }).toList());
        m.put("message", message == null || message.isBlank() ? null : message.strip());
        m.put("unsubscribeUrl", publicUrl + "/unsubscribe?token=" + token);
        // EmailSender đọc khoá này để thêm header List-Unsubscribe (nút "Hủy đăng ký" của Gmail / Yahoo).
        m.put("listUnsubscribeUrl", apiUrl + "/api/v1/marketing/unsubscribe?token=" + token);
        m.put("preferencesUrl", publicUrl + "/account/watches");
        return m;
    }

    private static long effectivePrice(Product product, Map<UUID, com.example.backend.dto.product.FlashSaleInfo> prices) {
        var sale = prices.get(product.getId());
        return sale != null && sale.applied() ? sale.salePrice() : product.getPrice();
    }

    // =================================================================== helper

    private MarketingCampaign lockPending(UUID campaignId) {
        MarketingCampaign c = campaigns.findForUpdate(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chiến dịch"));
        if (!c.isPending()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chiến dịch đã được xử lý (" + c.getStatus() + ")");
        }
        return c;
    }

    private Map<UUID, Product> productMap(MarketingCampaign c) {
        if (c.getProductId() == null) return Map.of();
        return products.findById(c.getProductId()).map(p -> Map.of(p.getId(), p)).orElse(Map.of());
    }

    private String staffName(UUID staffId) {
        return staffId == null ? null : users.findById(staffId).map(User::getFullName).orElse(null);
    }

    private static CampaignResponse toResponse(MarketingCampaign c, Map<UUID, Product> productsById, String decidedBy) {
        Product p = c.getProductId() == null ? null : productsById.get(c.getProductId());
        return new CampaignResponse(c.getId(), c.getTrigger(), c.getStatus(), c.getProductId(),
                p == null ? null : p.getName(), p == null ? null : p.getImageUrl(), p == null ? null : p.getPrice(),
                c.getOldPrice(), c.getNewPrice(), c.getSummary(), c.getEligibleCount(), c.getSuppressedCount(),
                c.getSentCount(), c.getMessage(), decidedBy, c.getDecidedAt(), c.getDecisionNote(),
                c.getCreatedAt(), c.getUpdatedAt());
    }

    private String productUrl(Product p) {
        return publicUrl + "/products/" + p.getId();
    }

    private String absolute(String url) {
        if (url == null || url.isBlank()) return null;
        return url.startsWith("http") ? url : publicUrl + (url.startsWith("/") ? url : "/" + url);
    }

    private static String human(Duration d) {
        if (d.toDays() >= 1 && d.toHoursPart() == 0) return d.toDays() + " ngày";
        if (d.toHours() >= 1) return d.toHours() + " giờ";
        return Math.max(1, d.toMinutes()) + " phút";
    }

    private static String vnd(long amount) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount) + "đ";
    }

    private static long percent(long from, long to) {
        return from <= 0 ? 0 : Math.round((from - to) * 100.0 / from);
    }
}
