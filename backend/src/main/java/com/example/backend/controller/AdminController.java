package com.example.backend.controller;

import com.example.backend.dto.UserResponse;
import com.example.backend.dto.admin.*;
import com.example.backend.dto.order.*;
import com.example.backend.dto.product.ProductPageResponse;
import com.example.backend.service.AdminService;
import com.example.backend.service.AuditService;
import com.example.backend.service.OrderService;
import com.example.backend.service.PaymentReviewService;
import com.example.backend.service.ProductService;
import com.example.backend.service.ShipmentService;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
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
    private final ShipmentService shipments;
    private final PaymentReviewService paymentReviews;
    private final AuditService audit;
    public AdminController(AdminService admin, ProductService products, OrderService orders, ShipmentService shipments,
                           PaymentReviewService paymentReviews, AuditService audit) {
        this.admin = admin; this.products = products; this.orders = orders; this.shipments = shipments;
        this.paymentReviews = paymentReviews; this.audit = audit;
    }
    /** FR-34: audit log cho owner (SecurityConfig giới hạn OWNER); lọc tùy chọn theo resourceType. */
    @GetMapping("/audit")
    public AuditLogPageResponse audit(@RequestParam(required = false) String resourceType,
                                      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return audit.list(resourceType, page, size);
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

    // ---------- Vận chuyển: PROCESSING → READY_TO_SHIP → SHIPPING → DELIVERED / DELIVERY_FAILED → RETURNED ----------
    /** API-70: tạo vận đơn. */
    @PostMapping("/orders/{id}/shipments") @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createShipment(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                        @Valid @RequestBody CreateShipmentRequest request) {
        return shipments.create(staffId, id, request.carrier(), request.trackingNumber());
    }
    /** Sửa hãng / mã vận đơn nhập nhầm, trước khi shipper lấy hàng. */
    @PatchMapping("/orders/{id}/shipments")
    public OrderResponse updateShipment(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                        @Valid @RequestBody CreateShipmentRequest request) {
        return shipments.updateTracking(staffId, id, request.carrier(), request.trackingNumber());
    }
    /** API-71: đồng bộ trạng thái giao hàng (PICKED_UP, DELIVERED, FAILED, RETRY, RETURNED). */
    @PostMapping("/orders/{id}/delivery-syncs")
    public OrderResponse syncDelivery(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                      @Valid @RequestBody DeliverySyncRequest request) {
        return shipments.sync(staffId, id, request.event());
    }

    /** Xác nhận đã chuyển khoản hoàn tiền cho đơn SePay: REFUND_PENDING → REFUNDED. */
    @PostMapping("/orders/{id}/refund-confirmations")
    public OrderResponse confirmRefund(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                       @Valid @RequestBody RefundConfirmationRequest request) {
        return orders.confirmRefund(staffId, id, request.evidenceRef());
    }

    // ---------- Thanh toán SePay cần xem lại (trả trễ, sai số tiền, giao dịch trùng, void) ----------
    /** status: OPEN (mặc định), RESOLVED, ALL. */
    @GetMapping("/payment-reviews")
    public PaymentReviewPageResponse paymentReviews(@RequestParam(defaultValue = "OPEN") String status,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return paymentReviews.list(status, page, size);
    }
    /** Xử lý: REFUNDED kèm mã giao dịch chuyển khoản trả khách, hoặc NO_ACTION kèm ghi chú. */
    @PostMapping("/payment-reviews/{id}/resolutions")
    public PaymentReviewResponse resolvePaymentReview(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                                      @Valid @RequestBody ResolvePaymentReviewRequest request) {
        return paymentReviews.resolve(staffId, id, request.action(), request.reference());
    }

    /** Thông báo: các đơn khách đã xác nhận nhận hàng kể từ `since` (mặc định 7 ngày trước). */
    @GetMapping("/notifications/receipt-confirmations")
    public List<ReceiptConfirmation> receiptConfirmations(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(defaultValue = "20") int limit) {
        return orders.recentReceiptConfirmations(since != null ? since : Instant.now().minus(Duration.ofDays(7)), limit);
    }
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
    @PatchMapping("/staff/{id}/permissions")
    public StaffResponse permissions(@PathVariable UUID id, @Valid @RequestBody StaffPermissionsRequest request) {
        return admin.setPermissions(id, request.permissions());
    }
    @PatchMapping("/staff/{id}/role")
    public UserResponse role(@PathVariable UUID id, @Valid @RequestBody StaffRoleRequest request) { return admin.changeStaffRole(id, request.role()); }
}
