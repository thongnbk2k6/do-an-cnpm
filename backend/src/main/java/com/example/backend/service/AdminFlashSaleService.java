package com.example.backend.service;

import com.example.backend.dto.flashsale.AdminSaleResponse;
import com.example.backend.dto.flashsale.AdminSaleResponse.*;
import com.example.backend.dto.flashsale.FlashSaleDraft;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import com.example.backend.repository.FlashSaleItemRepository.CampaignSize;
import com.example.backend.repository.FlashSaleItemRepository.SalesTotals;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AdminFlashSaleService {
    private final FlashSaleRepository sales;
    private final FlashSaleItemRepository items;
    private final ProductRepository products;
    private final StaffRepository staff;
    private final AuditLogRepository audit;
    private final Clock clock;
    private final FlashSaleCache cache;

    public AdminFlashSaleService(FlashSaleRepository sales, FlashSaleItemRepository items, ProductRepository products,
                                 StaffRepository staff, AuditLogRepository audit, Clock clock, FlashSaleCache cache) {
        this.sales = sales;
        this.items = items;
        this.products = products;
        this.staff = staff;
        this.audit = audit;
        this.clock = clock;
        this.cache = cache;
    }

    @Transactional(readOnly = true)
    public List<Summary> list(String status) {
        Instant now = clock.instant();
        List<FlashSale> rows = sales.findAll(Sort.by(Sort.Direction.DESC, "startsAt")).stream()
                .filter(s -> status == null || s.getStatus().name().equals(status) || Phase.of(s, now).name().equals(status))
                .toList();
        if (rows.isEmpty()) return List.of();
        List<UUID> ids = rows.stream().map(FlashSale::getId).toList();
        var sizes = items.sizes(ids).stream().collect(Collectors.toMap(CampaignSize::getId, Function.identity()));
        var totals = items.campaignTotals(ids, OrderStatus.PENDING_PAYMENT, now, PricingService.RELEASED_STATUSES)
                .stream().collect(Collectors.toMap(SalesTotals::getId, Function.identity()));
        return rows.stream().map(s -> {
            var size = sizes.get(s.getId());
            return summary(s, now, size == null ? 0 : size.getProductCount(), size == null ? 0 : size.getQuota(),
                    totals.get(s.getId()));
        }).toList();
    }

    private Summary summary(FlashSale s, Instant now, long count, long quota, SalesTotals totals) {
        return new Summary(s.getId(), s.getName(), s.getStartsAt(), s.getEndsAt(), s.getStatus(), Phase.of(s, now),
                count, quota, totals == null ? 0 : totals.getSold(), totals == null ? 0 : totals.getHeld(),
                totals == null ? 0 : totals.getRevenue(), totals == null ? 0 : totals.getOrderCount());
    }

    @Transactional(readOnly = true)
    public AdminSaleResponse get(UUID id) {
        return detail(sales.findById(id).orElseThrow(AdminFlashSaleService::missing));
    }

    private AdminSaleResponse detail(FlashSale s) {
        Instant now = clock.instant();
        var ids = List.of(s.getId());
        var totals = items.itemTotals(ids, OrderStatus.PENDING_PAYMENT, now, PricingService.RELEASED_STATUSES)
                .stream().collect(Collectors.toMap(SalesTotals::getId, Function.identity()));
        List<String> warnings = new ArrayList<>();
        List<Item> rows = items.findByFlashSaleId(s.getId()).stream().map(i -> {
            Product p = i.getProduct();
            if (i.getQuota() > p.getQuantity()) warnings.add(p.getSku() + ": số suất vượt tồn kho.");
            var t = totals.get(i.getId());
            return new Item(p.getId(), p.getName(), p.getSku(), p.isActive(), p.getPrice(), p.getQuantity(),
                    i.getSalePrice(), i.getQuota(), i.getPerCustomerLimit(), t == null ? 0 : t.getSold(),
                    t == null ? 0 : t.getHeld(), t == null ? 0 : t.getRevenue());
        }).toList();
        SalesTotals total = items.campaignTotals(ids, OrderStatus.PENDING_PAYMENT, now, PricingService.RELEASED_STATUSES)
                .stream().findFirst().orElse(null);
        return new AdminSaleResponse(summary(s, now, rows.size(), rows.stream().mapToLong(Item::quota).sum(), total),
                s.getBadgeText(), s.getBannerTitle(), s.getBannerSubtitle(), s.getBannerImageUrl(), s.getThemeColor(),
                rows, warnings);
    }

    public AdminSaleResponse create(UUID actor, FlashSaleDraft draft) {
        FlashSale sale = sales.save(new FlashSale(UUID.randomUUID(), draft.name(), draft.startsAt(), draft.endsAt(),
                staff.getReferenceById(actor), clock.instant()));
        return writeDraft(sale, draft, actor, "CREATED");
    }

    public AdminSaleResponse update(UUID id, UUID actor, FlashSaleDraft draft) {
        var sale = locked(id);
        requireDraft(sale);
        return writeDraft(sale, draft, actor, "UPDATED");
    }

    private AdminSaleResponse writeDraft(FlashSale s, FlashSaleDraft draft, UUID actor, String action) {
        if (!draft.startsAt().isBefore(draft.endsAt())) throw invalid("Giờ kết thúc phải sau giờ bắt đầu.");
        var existing = items.findByFlashSaleId(s.getId()).stream()
                .collect(Collectors.toMap(i -> i.getProduct().getId(), Function.identity()));
        var productIds = draft.items().stream().map(FlashSaleDraft.Item::productId).toList();
        if (new HashSet<>(productIds).size() != productIds.size()) throw invalid("Danh sách có sản phẩm trùng.");
        var catalog = products.findAllById(productIds).stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        Instant now = clock.instant();
        s.setSchedule(draft.name().strip(), draft.startsAt(), draft.endsAt(), now);
        s.setAppearance(draft.badgeText(), draft.bannerTitle(), draft.bannerSubtitle(), draft.bannerImageUrl(), draft.themeColor(), now);
        for (var line : draft.items()) {
            Product p = catalog.get(line.productId());
            validateLine(p, line.salePrice(), line.quota(), line.perCustomerLimit());
            var item = existing.remove(p.getId());
            if (item == null) items.save(new FlashSaleItem(UUID.randomUUID(), s, p, line.salePrice(), line.quota(), line.perCustomerLimit()));
            else item.update(line.salePrice(), line.quota(), line.perCustomerLimit());
        }
        items.deleteAll(existing.values());
        record(actor, s, action);
        return detail(s);
    }

    private void validateLine(Product p, long price, int quota, int limit) {
        if (p == null || !p.isActive()) throw invalid("Sản phẩm không tồn tại hoặc đã ngừng bán.");
        if (price <= 0 || price >= p.getPrice()) throw invalid(p.getSku() + ": giá sale phải dương và thấp hơn giá gốc.");
        if (quota < 1 || limit < 1 || limit > quota) throw invalid(p.getSku() + ": giới hạn mỗi khách phải từ 1 đến số suất.");
    }

    public AdminSaleResponse publish(UUID id, UUID actor) {
        FlashSale s = locked(id);
        requireDraft(s);
        Instant now = clock.instant();
        if (!s.getEndsAt().isAfter(now)) throw invalid("Chiến dịch đã quá giờ kết thúc.");
        var lines = items.findByFlashSaleId(id);
        if (lines.isEmpty()) throw invalid("Cần ít nhất một sản phẩm để công bố.");
        lines.forEach(i -> validateLine(i.getProduct(), i.getSalePrice(), i.getQuota(), i.getPerCustomerLimit()));
        s.setStatus(FlashSaleStatus.PUBLISHED, now);
        try {
            sales.flush();
        } catch (DataIntegrityViolationException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                // PostgreSQL dùng 23P01 khi vi phạm EXCLUDE; bảng flash_sales có một ràng buộc loại này.
                if (cause instanceof SQLException sql && "23P01".equals(sql.getSQLState()))
                    throw conflict("Lịch trùng với một chiến dịch đã công bố.");
            }
            throw ex;
        }
        record(actor, s, "PUBLISHED");
        cache.invalidateAfterCommit();
        return detail(s);
    }

    public AdminSaleResponse end(UUID id, UUID actor) {
        FlashSale s = locked(id);
        Instant now = clock.instant();
        if (!s.isLive(now)) throw conflict("Chỉ có thể kết thúc sớm chiến dịch đang diễn ra.");
        s.endAt(now);
        record(actor, s, "ENDED");
        cache.invalidateAfterCommit();
        return detail(s);
    }

    public AdminSaleResponse cancel(UUID id, UUID actor) {
        FlashSale s = locked(id);
        Instant now = clock.instant();
        Phase phase = Phase.of(s, now);
        if (phase != Phase.DRAFT && phase != Phase.SCHEDULED) throw conflict("Chỉ có thể hủy bản nháp hoặc chiến dịch sắp diễn ra.");
        s.setStatus(FlashSaleStatus.CANCELLED, now);
        record(actor, s, "CANCELLED");
        cache.invalidateAfterCommit();
        return detail(s);
    }

    public void delete(UUID id, UUID actor) {
        FlashSale s = locked(id);
        requireDraft(s);
        sales.delete(s);
        record(actor, s, "DELETED");
    }

    private FlashSale locked(UUID id) { return sales.lockById(id).orElseThrow(AdminFlashSaleService::missing); }

    private void requireDraft(FlashSale s) {
        if (s.getStatus() != FlashSaleStatus.DRAFT) throw conflict("Thao tác này chỉ áp dụng cho bản nháp.");
    }

    private void record(UUID actor, FlashSale s, String action) {
        audit.save(new AuditLog(staff.getReferenceById(actor).getUser(), "FLASH_SALE_" + action, "FLASH_SALE", s.getId().toString()));
    }

    private static ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chiến dịch."); }
    private static ResponseStatusException invalid(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
}
