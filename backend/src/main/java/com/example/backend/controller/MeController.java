package com.example.backend.controller;

import com.example.backend.dto.me.*;
import com.example.backend.service.MeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Tài khoản của người đang đăng nhập (ACC-01~03). Sổ địa chỉ chỉ dành cho CUSTOMER (SecurityConfig). */
@RestController
@RequestMapping("/api/v1/me")
public class MeController {
    private final MeService me;
    public MeController(MeService me) { this.me = me; }

    @GetMapping public MeResponse get(@AuthenticationPrincipal UUID userId) { return me.get(userId); }
    @PatchMapping public MeResponse update(@AuthenticationPrincipal UUID userId, @Valid @RequestBody UpdateProfileRequest request) {
        return me.update(userId, request);
    }
    @PostMapping("/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal UUID userId, @Valid @RequestBody ChangePasswordRequest request) {
        me.changePassword(userId, request);
    }
    @PostMapping("/sessions/revocations") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutEverywhere(@AuthenticationPrincipal UUID userId) { me.logoutEverywhere(userId); }

    @GetMapping("/addresses") public List<AddressResponse> addresses(@AuthenticationPrincipal UUID userId) { return me.addresses(userId); }
    @PostMapping("/addresses") @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse create(@AuthenticationPrincipal UUID userId, @Valid @RequestBody AddressRequest request) {
        return me.createAddress(userId, request);
    }
    @PutMapping("/addresses/{id}")
    public AddressResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id, @Valid @RequestBody AddressRequest request) {
        return me.updateAddress(userId, id, request);
    }
    @DeleteMapping("/addresses/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) { me.deleteAddress(userId, id); }
}
