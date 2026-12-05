package com.example.backend.controller;

import com.example.backend.dto.build.BuildResponse;
import com.example.backend.dto.build.CreateBuildRequest;
import com.example.backend.dto.build.SelectBuildItemRequest;
import com.example.backend.dto.cart.CartResponse;
import com.example.backend.entity.CrmEventType;
import com.example.backend.service.CrmEventTracker;
import com.example.backend.service.PCBuildService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/builds")
public class PCBuildController {
    private final PCBuildService service;
    private final CrmEventTracker crm;

    public PCBuildController(PCBuildService service, CrmEventTracker crm) {
        this.service = service;
        this.crm = crm;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BuildResponse create(@AuthenticationPrincipal UUID userId,
                                @Valid @RequestBody CreateBuildRequest request) {
        return BuildResponse.from(service.create(userId, request.name(), request.targetBudget()));
    }

    @GetMapping
    public List<BuildResponse> list(@AuthenticationPrincipal UUID userId) {
        return service.list(userId).stream().map(BuildResponse::from).toList();
    }

    @GetMapping("/{buildId}")
    public BuildResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID buildId) {
        return BuildResponse.from(service.get(userId, buildId));
    }

    @PatchMapping("/{buildId}")
    public BuildResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID buildId,
                                @RequestBody Map<String, Object> request) {
        return BuildResponse.from(service.update(userId, buildId, request));
    }

    @PutMapping("/{buildId}/items")
    public BuildResponse selectProduct(@AuthenticationPrincipal UUID userId, @PathVariable UUID buildId,
                                       @RequestHeader(value = TrackingController.ANONYMOUS_HEADER, required = false) String anonymousId,
                                       @Valid @RequestBody SelectBuildItemRequest request) {
        BuildResponse build = BuildResponse.from(
                service.selectProduct(userId, buildId, request.productId(), request.quantity()));
        crm.track(anonymousId, userId, request.productId(), CrmEventType.ADD_TO_BUILD);   // sau khi lưu build đã commit
        return build;
    }

    @DeleteMapping("/{buildId}/items/{productId}")
    public BuildResponse removeProduct(@AuthenticationPrincipal UUID userId, @PathVariable UUID buildId,
                                       @PathVariable UUID productId) {
        return BuildResponse.from(service.removeProduct(userId, buildId, productId));
    }

    @DeleteMapping("/{buildId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID buildId) {
        service.delete(userId, buildId);
    }

    @PostMapping("/{buildId}/cart")
    public CartResponse addToCart(@AuthenticationPrincipal UUID userId, @PathVariable UUID buildId) {
        return service.addToCart(userId, buildId);
    }
}
