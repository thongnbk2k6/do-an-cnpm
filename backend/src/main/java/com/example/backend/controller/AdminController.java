package com.example.backend.controller;

import com.example.backend.dto.UserResponse;
import com.example.backend.dto.admin.*;
import com.example.backend.dto.order.*;
import com.example.backend.dto.product.ProductPageResponse;
import com.example.backend.service.AdminService;
import com.example.backend.service.OrderService;
import com.example.backend.service.ProductService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService admin;
    private final ProductService products;
    private final OrderService orders;
    public AdminController(AdminService admin, ProductService products, OrderService orders) {
        this.admin = admin; this.products = products; this.orders = orders;
    }
    @GetMapping("/products")
    public ProductPageResponse products(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category, @RequestParam(required = false) String brand,
            @RequestParam(required = false) Long minPrice, @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) Boolean inStock, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(defaultValue = "name,asc") String sort) {
        return products.listAdmin(keyword, category, brand, minPrice, maxPrice, inStock, page, size, sort);
    }
    @PostMapping("/inventory/{productId}/adjustments") @ResponseStatus(HttpStatus.CREATED)
    public InventoryAdjustmentResponse adjust(@AuthenticationPrincipal UUID staffId, @PathVariable UUID productId,
                                               @Valid @RequestBody InventoryAdjustmentRequest request) {
        return admin.adjust(staffId, productId, request);
    }
    @GetMapping("/orders")
    public OrderPageResponse orders(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return orders.listAdmin(page, size); }
    @GetMapping("/orders/{id}") public OrderResponse order(@PathVariable UUID id) { return orders.getAdmin(id); }
    @PatchMapping("/orders/{id}/status")
    public OrderResponse status(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id, @Valid @RequestBody OrderStatusRequest request) { return orders.updateStatus(staffId, id, request.status()); }
    @GetMapping("/reports/sales")
    public List<AdminService.SalesStatusReport> sales(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) { return admin.sales(from, to); }
    @GetMapping("/reports/inventory")
    public ProductPageResponse inventory(@RequestParam(defaultValue = "5") int threshold,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return admin.inventory(threshold, page, size); }
    @PostMapping("/staff") @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createStaff(@Valid @RequestBody CreateStaffRequest request) { return admin.createStaff(request); }
    @GetMapping("/staff")
    public StaffPageResponse staff(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return admin.staff(page, size); }
    @PatchMapping("/staff/{id}/role")
    public UserResponse role(@PathVariable UUID id, @Valid @RequestBody StaffRoleRequest request) { return admin.changeStaffRole(id, request.role()); }
}
