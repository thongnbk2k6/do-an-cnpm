package com.example.backend.service;

import com.example.backend.dto.crm.CrmDashboardResponse;
import com.example.backend.dto.crm.CrmDashboardResponse.*;
import com.example.backend.repository.CrmDashboardRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dashboard CRM: tổng hợp tracking, email, bộ lọc chặn, chuyển đổi sau email và danh sách theo dõi. */
@Service
public class CrmDashboardService {
    private static final List<String> EMAIL_KINDS = List.of(RecommendationEngine.EMAIL_KIND, "PRODUCT_NOTICE");

    private final CrmDashboardRepository repo;
    private final ZoneId zone;
    private final int conversionWindowDays;

    public CrmDashboardService(CrmDashboardRepository repo,
                               @Value("${app.crm.zone:Asia/Ho_Chi_Minh}") String zone,
                               @Value("${app.crm.conversion-window-days:7}") int conversionWindowDays) {
        this.repo = repo;
        this.zone = ZoneId.of(zone);
        this.conversionWindowDays = conversionWindowDays;
    }

    @Transactional(readOnly = true)
    public CrmDashboardResponse dashboard(int days) {
        int range = Math.clamp(days, 1, 365);
        LocalDate today = LocalDate.now(zone);
        LocalDate firstDay = today.minusDays(range - 1L);
        Instant since = firstDay.atStartOfDay(zone).toInstant();

        CrmDashboardRepository.Audience audience = repo.audience();
        CrmDashboardRepository.WatchTotals watch = repo.watchTotals();

        // Ngày không có event vẫn hiện (giá trị 0) để trục thời gian liên tục.
        Map<String, CrmDashboardRepository.DailyEvents> byDay = repo.dailyEvents(since, zone.getId()).stream()
                .collect(Collectors.toMap(CrmDashboardRepository.DailyEvents::getDay, Function.identity()));
        List<DailyEvents> daily = new ArrayList<>(range);
        for (LocalDate d = firstDay; !d.isAfter(today); d = d.plusDays(1)) {
            var row = byDay.get(d.toString());
            daily.add(row == null ? new DailyEvents(d.toString(), 0, 0, 0, 0, 0)
                    : new DailyEvents(d.toString(), row.getViews(), row.getEngaged(), row.getAddToCart(),
                    row.getAddToBuild(), row.getWatches()));
        }

        // Luôn trả đủ 2 loại email (0 nếu chưa có) để giao diện không phải đoán.
        Map<String, CrmDashboardRepository.EmailKindStats> emailRows = repo.emailStats(since).stream()
                .collect(Collectors.toMap(CrmDashboardRepository.EmailKindStats::getKind, Function.identity()));
        List<EmailKind> emails = EMAIL_KINDS.stream().map(k -> {
            var r = emailRows.get(k);
            return r == null ? new EmailKind(k, 0, 0, 0, 0)
                    : new EmailKind(k, r.getPending(), r.getSent(), r.getFailed(), r.getSuppressed());
        }).toList();

        Map<String, CrmDashboardRepository.ConversionStats> convRows = repo.conversion(since, conversionWindowDays)
                .stream().collect(Collectors.toMap(CrmDashboardRepository.ConversionStats::getKind, Function.identity()));
        List<Conversion> conversion = EMAIL_KINDS.stream().map(k -> {
            var r = convRows.get(k);
            return r == null ? new Conversion(k, 0, 0, 0, 0)
                    : new Conversion(k, r.getEmails(), r.getVisited(), r.getAddedToCart(), r.getOrdered());
        }).toList();

        List<Suppression> suppression = repo.suppression(since).stream()
                .map(r -> new Suppression(r.getReason(), r.getTotal())).toList();
        List<WatchedProduct> topWatched = repo.topWatched(10).stream()
                .map(p -> new WatchedProduct(p.getProductId(), p.getName(), p.getImageUrl(), p.getPrice(), p.getStock(),
                        p.getWatchers(), p.getMaxWatchedPrice())).toList();

        long sent = emails.stream().mapToLong(EmailKind::sent).sum();
        Kpis kpis = new Kpis(audience.getTotal(), audience.getOptedIn(),
                audience.getTotal() == 0 ? 0 : (double) audience.getOptedIn() / audience.getTotal(),
                watch.getWatchers(), watch.getWatches(), sent);
        return new CrmDashboardResponse(range, conversionWindowDays, kpis, daily, emails, suppression, conversion,
                topWatched);
    }
}
