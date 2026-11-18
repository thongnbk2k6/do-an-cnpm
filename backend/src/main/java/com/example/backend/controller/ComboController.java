package com.example.backend.controller;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.service.ComboService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/combos")
public class ComboController {
    private final ComboService service;

    public ComboController(ComboService service) {
        this.service = service;
    }

    @GetMapping
    public List<ComboService.ComboResponse> list(@RequestParam(required = false) String useCase) {
        return service.list(useCase);
    }

    @GetMapping("/{comboId}")
    public ComboService.ComboResponse get(@PathVariable UUID comboId) {
        return service.get(comboId);
    }

    @PostMapping("/{comboId}/cart")
    public CartResponse addToCart(@AuthenticationPrincipal UUID userId, @PathVariable UUID comboId) {
        return service.addToCart(userId, comboId);
    }
}
