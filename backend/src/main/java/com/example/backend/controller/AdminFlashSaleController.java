package com.example.backend.controller;

import com.example.backend.dto.flashsale.*;
import com.example.backend.entity.StaffPermission;
import com.example.backend.service.*;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin/flash-sales")
public class AdminFlashSaleController {
    private final StaffAccess access;
    private final AdminFlashSaleService sales;

    public AdminFlashSaleController(StaffAccess access, AdminFlashSaleService sales) {
        this.access = access;
        this.sales = sales;
    }

    @GetMapping("/access")
    public Map<String, Boolean> access(@AuthenticationPrincipal UUID staffId) {
        return Map.of("canManage", access.has(staffId, StaffPermission.FLASH_SALE_MANAGE));
    }

    @GetMapping
    public List<AdminSaleResponse.Summary> list(@AuthenticationPrincipal UUID staffId,
                                               @RequestParam(required = false) String status) {
        require(staffId);
        return sales.list(status);
    }

    @GetMapping("/{id}")
    public AdminSaleResponse get(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id) {
        require(staffId);
        return sales.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminSaleResponse create(@AuthenticationPrincipal UUID staffId, @Valid @RequestBody FlashSaleDraft draft) {
        require(staffId);
        return sales.create(staffId, draft);
    }

    @PutMapping("/{id}")
    public AdminSaleResponse update(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                    @Valid @RequestBody FlashSaleDraft draft) {
        require(staffId);
        return sales.update(id, staffId, draft);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id) {
        require(staffId);
        sales.delete(id, staffId);
    }

    @PostMapping("/{id}/publish")
    public AdminSaleResponse publish(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id) {
        require(staffId);
        return sales.publish(id, staffId);
    }

    @PostMapping("/{id}/end")
    public AdminSaleResponse end(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id) {
        require(staffId);
        return sales.end(id, staffId);
    }

    @PostMapping("/{id}/cancel")
    public AdminSaleResponse cancel(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id) {
        require(staffId);
        return sales.cancel(id, staffId);
    }

    private void require(UUID staffId) {
        access.require(staffId, StaffPermission.FLASH_SALE_MANAGE);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> error(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(ex.getBody());
    }
}
