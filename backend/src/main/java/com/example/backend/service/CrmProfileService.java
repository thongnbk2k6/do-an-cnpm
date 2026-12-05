package com.example.backend.service;

import com.example.backend.dto.crm.*;
import com.example.backend.entity.*;
import com.example.backend.repository.CrmProfileRepository;
import com.example.backend.repository.CustomerProductInterestRepository;
import com.example.backend.repository.CustomerRepository;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.StaffRepository;
import com.example.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Hồ sơ CRM: tính giai đoạn vòng đời, danh sách / hồ sơ 360° cho nhân viên, giao khách cho nhân viên.
 *
 * Quy tắc giai đoạn (stageFor):
 *   đã mua ≥ 1 đơn  → AT_RISK nếu không hoạt động quá atRiskAfter, ngược lại REPEAT (≥ 2 đơn) / CUSTOMER
 *   chưa mua         → ENGAGED nếu tổng điểm quan tâm ≥ engagedThreshold, ngược lại LEAD
 * "Đã mua" = đơn DELIVERED hoặc COMPLETED.
 */
@Service
public class CrmProfileService {
    static final Set<OrderStatus> PURCHASED = EnumSet.of(OrderStatus.DELIVERED, OrderStatus.COMPLETED);
    private static final int REFRESH_CHUNK = 500;

    private final CrmProfileRepository profiles;
    private final CustomerProductInterestRepository interests;
    private final CustomerRepository customers;
    private final UserRepository users;
    private final StaffRepository staffMembers;
    private final ProductRepository products;
    private final BigDecimal engagedThreshold;
    private final Duration atRiskAfter;

    public CrmProfileService(CrmProfileRepository profiles, CustomerProductInterestRepository interests,
                             CustomerRepository customers, UserRepository users, StaffRepository staffMembers,
                             ProductRepository products,
                             @Value("${app.crm.engaged-threshold:15}") BigDecimal engagedThreshold,
                             @Value("${app.crm.at-risk-after:P90D}") Duration atRiskAfter) {
        this.profiles = profiles;
        this.interests = interests;
        this.customers = customers;
        this.users = users;
        this.staffMembers = staffMembers;
        this.products = products;
        this.engagedThreshold = engagedThreshold;
        this.atRiskAfter = atRiskAfter;
    }

    // ---------------------------------------------------------------- quy tắc giai đoạn

    static LifecycleStage stageFor(int orderCount, Instant lastOrderAt, Instant lastActivityAt, BigDecimal totalScore,
                                   Instant now, BigDecimal engagedThreshold, Duration atRiskAfter) {
        if (orderCount > 0) {
            Instant lastSeen = latest(lastOrderAt, lastActivityAt);
            if (lastSeen != null && lastSeen.isBefore(now.minus(atRiskAfter))) return LifecycleStage.AT_RISK;
            return orderCount >= 2 ? LifecycleStage.REPEAT : LifecycleStage.CUSTOMER;
        }
        return totalScore.compareTo(engagedThreshold) >= 0 ? LifecycleStage.ENGAGED : LifecycleStage.LEAD;
    }

    // ---------------------------------------------------------------- cập nhật

    /** Có hoạt động mới của khách (event, đăng nhập gộp lịch sử): tạo hồ sơ nếu chưa có rồi tính lại. */
    @Transactional
    public void onActivity(UUID customerId) {
        if (!profiles.existsById(customerId)) {
            if (!customers.existsById(customerId)) return;
            profiles.save(new CrmProfile(customerId, Instant.now()));
        }
        refresh(List.of(customerId));
    }

    /** Tính lại giai đoạn cho mọi khách (job đêm, nút "Cập nhật ngay"). Trả về số khách đã xử lý. */
    @Transactional
    public int refreshAll() {
        profiles.insertMissing();
        List<UUID> ids = profiles.findAllIds();
        for (int i = 0; i < ids.size(); i += REFRESH_CHUNK) {
            refresh(ids.subList(i, Math.min(i + REFRESH_CHUNK, ids.size())));
        }
        return ids.size();
    }

    /** Vài truy vấn gom nhóm cho cả lô khách, không truy vấn riêng từng người. */
    private void refresh(Collection<UUID> ids) {
        Instant now = Instant.now();
        Map<UUID, CrmProfileRepository.OrderStat> orders = profiles.orderStats(ids, PURCHASED).stream()
                .collect(Collectors.toMap(CrmProfileRepository.OrderStat::getCustomerId, Function.identity()));
        Map<UUID, Instant> activity = profiles.activityStats(ids).stream()
                .collect(Collectors.toMap(CrmProfileRepository.ActivityStat::getCustomerId,
                        CrmProfileRepository.ActivityStat::getLastActivityAt));
        Map<UUID, BigDecimal> totals = totalsOf(ids);

        for (CrmProfile p : profiles.findAllById(ids)) {
            CrmProfileRepository.OrderStat o = orders.get(p.getCustomerId());
            int orderCount = o == null ? 0 : (int) o.getOrders();
            Instant lastOrderAt = o == null ? null : o.getLastOrderAt();
            Instant lastActivityAt = activity.get(p.getCustomerId());
            BigDecimal total = totals.getOrDefault(p.getCustomerId(), BigDecimal.ZERO);
            LifecycleStage stage = stageFor(orderCount, lastOrderAt, lastActivityAt, total,
                    now, engagedThreshold, atRiskAfter);
            p.applySnapshot(orderCount, lastOrderAt, lastActivityAt, stage, now);
        }
    }

    // ---------------------------------------------------------------- màn hình CRM

    @Transactional(readOnly = true)
    public CrmOverviewResponse overview(long pendingNotices, long pendingCampaigns) {
        Map<LifecycleStage, Long> counts = new EnumMap<>(LifecycleStage.class);
        for (LifecycleStage s : LifecycleStage.values()) counts.put(s, 0L);
        profiles.countByStage().forEach(c -> counts.put(c.getStage(), c.getTotal()));
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        return new CrmOverviewResponse(counts, total,
                profiles.countByStageAndAssignedStaffIdIsNull(LifecycleStage.ENGAGED), pendingNotices, pendingCampaigns);
    }

    @Transactional(readOnly = true)
    public CrmCustomerPage search(LifecycleStage stage, UUID assignee, String q, int page, int size) {
        String like = q == null || q.isBlank() ? "" : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        Page<CrmProfile> result = profiles.search(stage, assignee, like,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)));
        List<UUID> ids = result.getContent().stream().map(CrmProfile::getCustomerId).toList();

        Map<UUID, User> people = usersById(ids);
        Map<UUID, BigDecimal> totals = totalsOf(ids);
        Map<UUID, UUID> topProductIds = ids.isEmpty() ? Map.of() : interests.topInterestPerCustomer(ids).stream()
                .collect(Collectors.toMap(CustomerProductInterestRepository.TopInterest::getCustomerId,
                        CustomerProductInterestRepository.TopInterest::getProductId));
        Map<UUID, String> productNames = products.findAllById(new HashSet<>(topProductIds.values())).stream()
                .collect(Collectors.toMap(Product::getId, Product::getName));
        Map<UUID, StaffOption> staff = staffOptionsById(result.getContent().stream()
                .map(CrmProfile::getAssignedStaffId).filter(Objects::nonNull).collect(Collectors.toSet()));

        List<CrmCustomerRow> rows = result.getContent().stream().map(p -> {
            User u = people.get(p.getCustomerId());
            UUID topId = topProductIds.get(p.getCustomerId());
            return new CrmCustomerRow(p.getCustomerId(), u == null ? null : u.getFullName(), u == null ? null : u.getEmail(),
                    p.getStage(), totals.getOrDefault(p.getCustomerId(), BigDecimal.ZERO),
                    topId == null ? null : new CrmCustomerRow.ProductRef(topId, productNames.get(topId)),
                    p.getOrderCount(), p.getLastActivityAt(),
                    // Map.of() không nhận khoá null → kiểm tra trước khi tra
                    p.getAssignedStaffId() == null ? null : staff.get(p.getAssignedStaffId()));
        }).toList();
        return new CrmCustomerPage(rows, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    /** Hồ sơ 360°; tính lại giai đoạn trước để số liệu luôn mới. recentActivity do controller ghép từ TrackingService. */
    @Transactional
    public CrmCustomerDetail detail(UUID customerId, List<ActivityResponse> recentActivity) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng"));
        onActivity(customerId);
        CrmProfile p = profiles.findById(customerId).orElseThrow();

        List<CustomerProductInterest> top = interests.findByCustomerIdOrderByScoreDesc(customerId, PageRequest.of(0, 10));
        Map<UUID, Product> byId = products.findAllById(top.stream().map(CustomerProductInterest::getProductId).toList())
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        List<CrmCustomerDetail.Interest> ranking = top.stream()
                .filter(i -> byId.containsKey(i.getProductId()))
                .map(i -> {
                    Product pr = byId.get(i.getProductId());
                    return new CrmCustomerDetail.Interest(pr.getId(), pr.getName(), pr.getImageUrl(), pr.getPrice(),
                            i.getScore(), i.getLastEventAt());
                }).toList();

        User u = customer.getUser();
        StaffOption assigned = p.getAssignedStaffId() == null ? null
                : staffOptionsById(Set.of(p.getAssignedStaffId())).get(p.getAssignedStaffId());
        return new CrmCustomerDetail(customerId, u.getFullName(), u.getEmail(), customer.getPhone(),
                p.getStage(), p.getStageChangedAt(), p.getOrderCount(), p.getLastOrderAt(), p.getLastActivityAt(),
                p.isMarketingOptIn(), p.getCreatedAt(), assigned,
                totalsOf(List.of(customerId)).getOrDefault(customerId, BigDecimal.ZERO), ranking, recentActivity);
    }

    /** Lựa chọn nhận email gợi ý & ưu đãi của khách. */
    @Transactional
    public MarketingPreference marketingPreference(UUID customerId) {
        CrmProfile p = getOrCreate(customerId);
        return new MarketingPreference(p.isMarketingOptIn(), p.getMarketingOptInAt());
    }

    @Transactional
    public MarketingPreference setMarketingOptIn(UUID customerId, boolean optIn) {
        CrmProfile p = getOrCreate(customerId);
        p.setMarketingOptIn(optIn, Instant.now());
        return new MarketingPreference(p.isMarketingOptIn(), p.getMarketingOptInAt());
    }

    private CrmProfile getOrCreate(UUID customerId) {
        return profiles.findById(customerId).orElseGet(() -> {
            if (!customers.existsById(customerId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ tài khoản khách hàng");
            }
            return profiles.save(new CrmProfile(customerId, Instant.now()));
        });
    }

    /** Giao (hoặc bỏ giao, staffId = null) khách cho một nhân viên. */
    @Transactional
    public StaffOption assign(UUID customerId, UUID staffId) {
        onActivity(customerId);
        CrmProfile p = profiles.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng"));
        if (staffId != null && !staffMembers.existsById(staffId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nhân viên không tồn tại");
        }
        p.assignTo(staffId);
        return staffId == null ? null : staffOptionsById(Set.of(staffId)).get(staffId);
    }

    /** Danh sách nhân viên để chọn khi giao khách. */
    @Transactional(readOnly = true)
    public List<StaffOption> staffOptions() {
        return staffMembers.findAll().stream()
                .map(s -> new StaffOption(s.getId(), s.getUser().getFullName(), s.getRole()))
                .sorted(Comparator.comparing(StaffOption::fullName, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    // ---------------------------------------------------------------- helper

    private Map<UUID, BigDecimal> totalsOf(Collection<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return interests.totals(ids).stream().collect(Collectors.toMap(
                CustomerProductInterestRepository.CustomerTotal::getCustomerId,
                t -> t.getTotal().setScale(2, RoundingMode.HALF_UP)));
    }

    private Map<UUID, User> usersById(Collection<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return users.findAllById(ids).stream().collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private Map<UUID, StaffOption> staffOptionsById(Set<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return staffMembers.findAllById(ids).stream().collect(Collectors.toMap(Staff::getId,
                s -> new StaffOption(s.getId(), s.getUser().getFullName(), s.getRole())));
    }

    private static Instant latest(Instant a, Instant b) {
        if (a == null) return b;
        if (b == null) return a;
        return a.isAfter(b) ? a : b;
    }
}
