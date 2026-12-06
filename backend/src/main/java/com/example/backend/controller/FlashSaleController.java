package com.example.backend.controller;

import com.example.backend.dto.flashsale.CurrentFlashSaleResponse;
import com.example.backend.service.FlashSaleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/flash-sales")
public class FlashSaleController {
    private final FlashSaleService service;

    public FlashSaleController(FlashSaleService service) {
        this.service = service;
    }

    /** Chiến dịch đang diễn ra (công khai). Không có chiến dịch nào thì 204: giao diện hiển thị như bình thường. */
    @GetMapping("/current")
    public ResponseEntity<CurrentFlashSaleResponse> current() {
        return service.current().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }
}
