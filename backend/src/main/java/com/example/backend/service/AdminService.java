package com.example.backend.service;

import com.example.backend.dto.UserResponse;
import com.example.backend.dto.admin.*;
import com.example.backend.dto.product.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import com.example.backend.event.ProductChangedEvent;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    private final ProductRepository products;
    private final UserRepository users;
    private final StaffRepository staffMembers;
    private final CustomerRepository customers;
    private final InventoryAdjustmentRepository adjustments;
    private final CustomerOrderRepository orders;
    private final PasswordEncoder passwords;
    private final EntityManager entityManager;
    private final InventoryService inventory;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public AdminService(ProductRepository products, UserRepository users, StaffRepository staffMembers, CustomerRepository customers,
                        InventoryAdjustmentRepository adjustments, CustomerOrderRepository orders,
                        PasswordEncoder passwords, EntityManager entityManager,
                        InventoryService inventory, Clock clock, ApplicationEventPublisher events) {
        this.events = events;
        this.products = products; this.users = users; this.staffMembers = staffMembers; this.customers = customers;
        this.adjustments = adjustments; this.orders = orders;
        this.passwords = passwords; this.entityManager = entityManager;
        this.inventory = inventory;
        this.clock = clock;
    }
    @Transactional
    public InventoryAdjustmentResponse adjust(UUID staffId, UUID productId, InventoryAdjustmentRequest request) {
        if (request.change() == 0) throw bad("Adjustment must not be zero");
        Staff staff = staffMembers.findById(staffId).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff account required"));
        Product product = products.findForUpdate(productId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
        int before = product.getQuantity();
        int after;
        try { after = Math.addExact(before, request.change()); }
        catch (ArithmeticException ex) { throw bad("Stock quantity exceeds supported limit"); }
        if (after < 0) throw bad("Stock cannot be negative");
        if (request.change() < 0) {
            long held = inventory.reservedQuantities(List.of(productId), clock.instant()).getOrDefault(productId, 0L);
            if (after < held) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock cannot be lower than reserved quantity");
            }
        }
        product.setQuantity(after);
        events.publishEvent(ProductChangedEvent.stock(productId, before, after));   // CRM: có hàng lại → đề xuất thông báo
        String reason = request.reason().trim();
        InventoryAdjustment entry = adjustments.save(new InventoryAdjustment(product, staff, request.change(), before, after, reason));
        return new InventoryAdjustmentResponse(entry.getId(), productId, request.change(), before, after, reason, entry.getCreatedAt());
    }
    @Transactional
    public UserResponse createStaff(CreateStaffRequest request) {
        String email = request.email().trim();
        if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        User user = new User(UUID.randomUUID(), email, request.fullName().trim(), passwords.encode(request.password()), Role.STAFF);
        try {
            User saved = users.saveAndFlush(user);
            staffMembers.saveAndFlush(new Staff(saved, StaffPermission.DEFAULT_STAFF));
            return userResponse(saved);
        }
        catch (DataIntegrityViolationException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use", ex); }
    }
    @Transactional(readOnly = true)
    public StaffPageResponse staff(int page, int size) {
        checkPage(page, size);
        var result = users.findByRole(Role.STAFF, PageRequest.of(page, size, Sort.by("email").and(Sort.by("id"))));
        return new StaffPageResponse(result.getContent().stream().map(AdminService::userResponse).toList(), page, size, result.getTotalElements());
    }
    @Transactional
    public UserResponse changeStaffRole(UUID id, Role role) {
        if (role != Role.CUSTOMER && role != Role.STAFF) throw bad("Staff role must be STAFF or CUSTOMER");
        User user = users.findForUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff not found"));
        if (user.getRole() != Role.STAFF) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff not found");
        if (role == Role.STAFF) return userResponse(user);
        // Chuyển subtype Staff -> Customer. Khóa ngoại (user_id, role) buộc phải xóa subtype cũ trước khi đổi role,
        // nên flush từng bước để Hibernate không gộp và sắp xếp lại thứ tự câu lệnh.
        Staff staff = staffMembers.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff not found"));
        try {
            staffMembers.delete(staff);
            staffMembers.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nhân viên đã xử lý đơn hoặc điều chỉnh kho nên không thể chuyển thành khách hàng", ex);
        }
        user.setRole(role);
        users.flush();
        customers.save(new Customer(user, null));
        return userResponse(user);
    }
    @Transactional(readOnly = true)
    public List<SalesStatusReport> sales(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) throw bad("Invalid date range");
        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end;
        try { end = to.plusDays(1).atStartOfDay(zone).toInstant(); }
        catch (DateTimeException ex) { throw bad("Invalid date range"); }
        return orders.summarizeByStatus(start, end).stream()
                .map(row -> new SalesStatusReport((OrderStatus) row[0], ((Number) row[1]).longValue(), ((Number) row[2]).longValue())).toList();
    }
    @Transactional(readOnly = true)
    public ProductPageResponse inventory(int threshold, int page, int size) {
        if (threshold < 0) throw bad("Threshold must not be negative");
        checkPage(page, size);
        var result = products.findByQuantityLessThanEqual(threshold, PageRequest.of(page, size, Sort.by("quantity").and(Sort.by("id"))));
        return new ProductPageResponse(result.getContent().stream().map(ProductResponse::from).toList(), page, size, result.getTotalElements());
    }
    public record SalesStatusReport(OrderStatus status, long orderCount, long orderValue) {}
    private static UserResponse userResponse(User u) { return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole()); }
    private static void checkPage(int page, int size) { if (page < 0 || size < 1 || size > 100) throw bad("Invalid pagination"); }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
