package com.example.backend.controller;

import com.example.backend.dto.crm.*;
import com.example.backend.entity.CrmEventType;
import com.example.backend.service.CrmEventTracker;
import com.example.backend.service.CrmProfileService;
import com.example.backend.service.WatchService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Khách theo dõi sản phẩm + lựa chọn nhận email marketing. Chỉ CUSTOMER (SecurityConfig). */
@RestController
@RequestMapping("/api/v1")
public class WatchController {
    private final WatchService watches;
    private final CrmProfileService profiles;
    private final CrmEventTracker crm;

    public WatchController(WatchService watches, CrmProfileService profiles, CrmEventTracker crm) {
        this.watches = watches;
        this.profiles = profiles;
        this.crm = crm;
    }

    @GetMapping("/watches")
    public List<WatchItem> list(@AuthenticationPrincipal UUID customerId) {
        return watches.list(customerId);
    }

    @GetMapping("/watches/{productId}")
    public WatchStatus status(@AuthenticationPrincipal UUID customerId, @PathVariable UUID productId) {
        return watches.status(customerId, productId);
    }

    /** Theo dõi; lượt theo dõi mới được ghi event WATCH (+10 điểm quan tâm) nếu khách đồng ý tracking. */
    @PutMapping("/watches/{productId}")
    public WatchStatus watch(@AuthenticationPrincipal UUID customerId, @PathVariable UUID productId,
                             @RequestHeader(value = TrackingController.ANONYMOUS_HEADER, required = false) String anonymousId) {
        if (watches.watch(customerId, productId)) {
            crm.track(anonymousId, customerId, productId, CrmEventType.WATCH);
        }
        return watches.status(customerId, productId);
    }

    @DeleteMapping("/watches/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unwatch(@AuthenticationPrincipal UUID customerId, @PathVariable UUID productId) {
        watches.unwatch(customerId, productId);
    }

    @GetMapping("/me/marketing")
    public MarketingPreference marketing(@AuthenticationPrincipal UUID customerId) {
        return profiles.marketingPreference(customerId);
    }

    @PutMapping("/me/marketing")
    public MarketingPreference setMarketing(@AuthenticationPrincipal UUID customerId,
                                            @Valid @RequestBody MarketingPreferenceRequest request) {
        return profiles.setMarketingOptIn(customerId, request.marketingOptIn());
    }
}
