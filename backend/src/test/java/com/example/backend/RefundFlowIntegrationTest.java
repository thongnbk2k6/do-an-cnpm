package com.example.backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.entity.*;
import com.example.backend.repository.PaymentReviewRepository;
import com.example.backend.security.JwtService;
import com.example.backend.service.OrderService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Hủy và hoàn tiền đơn SePay đã thanh toán, chạy trên PostgreSQL thật; mỗi test rollback. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RefundFlowIntegrationTest {
    @Autowired EntityManager entityManager;
    @Autowired OrderService orders;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired PaymentReviewRepository reviewRepo;

    private UUID customerId;
    private UUID staffId;
    private UUID productId;

    private String bearer(UUID userId) {
        return "Bearer " + jwt.generateAccessToken(entityManager.find(User.class, userId));
    }

    /** Đơn SePay đã thanh toán (đã trừ kho) ở trạng thái cho trước, 2 sản phẩm, kho còn 5. */
    private UUID paidSepayOrder(OrderStatus statusAfterPayment) {
        String suffix = UUID.randomUUID().toString();
        var category = new Category(UUID.randomUUID(), "R-" + suffix, "Refund test");
        var product = new Product(UUID.randomUUID(), "REFUND-" + suffix, "Test Product", "Test",
                null, 50000L, 5, null, category, Map.of());
        var customerUser = new User(UUID.randomUUID(), "c-" + suffix + "@example.test", "Customer", "x", Role.CUSTOMER);
        var staffUser = new User(UUID.randomUUID(), "s-" + suffix + "@example.test", "Staff", "x", Role.STAFF);
        entityManager.persist(category);
        entityManager.persist(product);
        entityManager.persist(customerUser);
        entityManager.persist(staffUser);
        var customer = new Customer(customerUser, null);
        entityManager.persist(customer);
        entityManager.persist(new Staff(staffUser, Set.of()));

        Instant now = Instant.now();
        var order = CustomerOrder.pendingSepay(customer, 100000L, "An", "123", "Street", "Ward", "Province",
                now, now.plusSeconds(900), UUID.randomUUID());
        entityManager.persist(order);
        entityManager.persist(new OrderItem(order, 1, product, 2));
        var payment = Payment.pendingSepay(order, now);
        payment.recordCapture("SEPAY-ORDER-" + suffix, "TXN-" + suffix, true, now);
        entityManager.persist(payment);
        order.transitionTo(statusAfterPayment);
        entityManager.flush();
        entityManager.clear();

        customerId = customerUser.getId();
        staffId = staffUser.getId();
        productId = product.getId();
        return order.getId();
    }

    private String orderStatus(UUID orderId) {
        entityManager.flush();
        return jdbc.queryForObject("select status from customer_orders where id = ?", String.class, orderId);
    }

    private int stock() {
        entityManager.flush();
        return jdbc.queryForObject("select stock_quantity from products where id = ?", Integer.class, productId);
    }

    private String confirmRefundBody(String ref) {
        return "{\"evidenceRef\":\"" + ref + "\"}";
    }

    @Test
    void paidSepayOrderIsCancelledByStaffThenRefunded() throws Exception {
        UUID orderId = paidSepayOrder(OrderStatus.PROCESSING);
        String customer = bearer(customerId), staff = bearer(staffId);
        String refundUrl = "/api/v1/admin/orders/" + orderId + "/refund-confirmations";

        mvc.perform(post("/api/v1/orders/" + orderId + "/cancellations").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCEL_REQUESTED"));

        orders.decideCancellation(staffId, orderId, true);
        assertEquals("REFUND_PENDING", orderStatus(orderId));
        assertEquals(7, stock());
        assertEquals("PENDING", jdbc.queryForObject(
                "select status from payments where order_id = ? and type = 'REFUND'", String.class, orderId));

        // Khách không được xác nhận hoàn tiền; thiếu mã chứng từ → 400.
        mvc.perform(post(refundUrl).header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content(confirmRefundBody("FT-1"))).andExpect(status().isForbidden());
        mvc.perform(post(refundUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content(confirmRefundBody(" "))).andExpect(status().isBadRequest());

        String ref = "FT-" + orderId;
        mvc.perform(post(refundUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(confirmRefundBody(ref)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        entityManager.flush();
        var refund = jdbc.queryForMap(
                "select status, refund_evidence_ref, refund_confirmed_by from payments where order_id = ? and type = 'REFUND'",
                orderId);
        assertEquals("SUCCESS", refund.get("status"));
        assertEquals(ref, refund.get("refund_evidence_ref"));
        assertEquals(staffId, refund.get("refund_confirmed_by"));
        assertEquals(List.of("CANCEL_REQUESTED", "REFUND_PENDING", "REFUNDED"),
                jdbc.queryForList("select new_status from order_status_history where order_id = ? order by created_at",
                        String.class, orderId));

        // Khách thấy khoản hoàn và mã giao dịch để đối chiếu với ngân hàng.
        mvc.perform(get("/api/v1/orders/" + orderId).header("Authorization", customer))
                .andExpect(jsonPath("$.refund.status").value("SUCCESS"))
                .andExpect(jsonPath("$.refund.amount").value(100000))
                .andExpect(jsonPath("$.refund.evidenceRef").value(ref))
                .andExpect(jsonPath("$.refund.completedAt").exists());
        assertEquals(List.of("ORDER_CANCELLATION_APPROVED", "ORDER_REFUND_CONFIRMED"), jdbc.queryForList(
                "select action from audit_logs where resource_type = 'ORDER' and resource_id = ? order by created_at",
                String.class, orderId.toString()));

        // Xác nhận lần hai → 409, không đổi gì.
        mvc.perform(post(refundUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content(confirmRefundBody(ref + "-2"))).andExpect(status().isConflict());
    }

    @Test
    void rejectedSepayCancellationRestoresPreviousStatusWithoutRefund() {
        UUID orderId = paidSepayOrder(OrderStatus.ON_HOLD);
        orders.requestCancellation(customerId, orderId);
        orders.decideCancellation(staffId, orderId, false);

        assertEquals("ON_HOLD", orderStatus(orderId));
        assertEquals(5, stock());
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from payments where order_id = ? and type = 'REFUND'", Integer.class, orderId));
    }

    @Test
    void shippedSepayOrderCannotBeCancelled() throws Exception {
        UUID orderId = paidSepayOrder(OrderStatus.READY_TO_SHIP);
        mvc.perform(post("/api/v1/orders/" + orderId + "/cancellations").header("Authorization", bearer(customerId)))
                .andExpect(status().isConflict());
        assertEquals("READY_TO_SHIP", orderStatus(orderId));
    }

    @Test
    void refundCannotBeConfirmedBeforeOrderWaitsForRefund() throws Exception {
        UUID orderId = paidSepayOrder(OrderStatus.CONFIRMED);
        mvc.perform(post("/api/v1/admin/orders/" + orderId + "/refund-confirmations")
                        .header("Authorization", bearer(staffId)).contentType(MediaType.APPLICATION_JSON)
                        .content(confirmRefundBody("FT-EARLY")))
                .andExpect(status().isConflict());
        assertEquals("CONFIRMED", orderStatus(orderId));
    }

    @Test
    void evidenceReferenceCannotBeReusedForAnotherOrder() {
        UUID first = paidSepayOrder(OrderStatus.CONFIRMED);
        UUID firstStaff = staffId;
        orders.requestCancellation(customerId, first);
        orders.decideCancellation(firstStaff, first, true);
        orders.confirmRefund(firstStaff, first, "FT-SAME");

        UUID second = paidSepayOrder(OrderStatus.CONFIRMED);
        orders.requestCancellation(customerId, second);
        orders.decideCancellation(staffId, second, true);
        var ex = assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> orders.confirmRefund(staffId, second, "FT-SAME"));
        assertEquals(409, ex.getStatusCode().value());
        assertEquals("REFUND_PENDING", orderStatus(second));
    }

    /** Khách trả tiền sau khi đơn SePay đã hết hạn: hệ thống hủy đơn, tạo khoản hoàn chờ xử lý và ghi review. */
    private UUID latePaymentReview() {
        UUID orderId = paidSepayOrder(OrderStatus.CANCELLED);
        // paidSepayOrder ghi nhận capture đã áp dụng; ở đây cần capture không áp dụng như SepayPaymentService.
        jdbc.update("update payments set applied_to_order = false where order_id = ? and type = 'PAYMENT'", orderId);
        Payment charge = entityManager.createQuery(
                "select p from Payment p where p.order.id = :id and p.type = :type", Payment.class)
                .setParameter("id", orderId).setParameter("type", PaymentType.PAYMENT).getSingleResult();
        entityManager.refresh(charge);
        entityManager.persist(Payment.pendingRefund(charge, Instant.now()));
        entityManager.flush();
        reviewRepo.insertIfAbsent(charge.getId(), "CAPTURE_NOT_APPLIED", "TXN-" + orderId, 100000L, Instant.now());
        return jdbc.queryForObject("select id from payment_reviews where payment_id = ?", UUID.class, charge.getId());
    }

    private String resolveBody(String action, String reference) {
        return "{\"action\":\"" + action + "\",\"reference\":\"" + reference + "\"}";
    }

    @Test
    void staffRefundsLatePaymentFromReviewList() throws Exception {
        UUID reviewId = latePaymentReview();
        String staff = bearer(staffId);
        String resolveUrl = "/api/v1/admin/payment-reviews/" + reviewId + "/resolutions";

        mvc.perform(get("/api/v1/admin/payment-reviews").header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + reviewId + "')].reason").value("CAPTURE_NOT_APPLIED"))
                .andExpect(jsonPath("$.items[?(@.id == '" + reviewId + "')].refundStatus").value("PENDING"));
        mvc.perform(get("/api/v1/admin/payment-reviews").header("Authorization", bearer(customerId)))
                .andExpect(status().isForbidden());
        mvc.perform(post(resolveUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content(resolveBody("DELETE", "x"))).andExpect(status().isBadRequest());

        String ref = "FT-LATE-" + reviewId;
        mvc.perform(post(resolveUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(resolveBody("REFUNDED", ref)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution").value("REFUNDED"))
                .andExpect(jsonPath("$.resolutionRef").value(ref))
                .andExpect(jsonPath("$.refundStatus").value("SUCCESS"));
        entityManager.flush();
        assertEquals(ref, jdbc.queryForObject(
                "select refund_evidence_ref from payments where type = 'REFUND' and original_payment_id = "
                        + "(select payment_id from payment_reviews where id = ?)", String.class, reviewId));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from audit_logs where action = 'PAYMENT_REVIEW_REFUNDED' and resource_id = ?",
                Integer.class, reviewId.toString()));

        // Đã xử lý thì không xử lý lại; danh sách OPEN không còn, RESOLVED có.
        mvc.perform(post(resolveUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content(resolveBody("NO_ACTION", "again"))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/admin/payment-reviews").header("Authorization", staff))
                .andExpect(jsonPath("$.items[?(@.id == '" + reviewId + "')]").isEmpty());
        mvc.perform(get("/api/v1/admin/payment-reviews?status=RESOLVED").header("Authorization", staff))
                .andExpect(jsonPath("$.items[?(@.id == '" + reviewId + "')]").isNotEmpty());

        // Mã chứng từ đã dùng không được dùng lại cho review khác.
        UUID other = latePaymentReview();
        mvc.perform(post("/api/v1/admin/payment-reviews/" + other + "/resolutions").header("Authorization", bearer(staffId))
                .contentType(MediaType.APPLICATION_JSON).content(resolveBody("REFUNDED", ref)))
                .andExpect(status().isConflict());
    }

    @Test
    void reviewCanBeClosedWithoutRefund() throws Exception {
        UUID reviewId = latePaymentReview();
        mvc.perform(post("/api/v1/admin/payment-reviews/" + reviewId + "/resolutions").header("Authorization", bearer(staffId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resolveBody("NO_ACTION", "Khach chuyen nham, ngan hang da tra lai")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution").value("NO_ACTION"))
                .andExpect(jsonPath("$.refundStatus").value("PENDING"));
        mvc.perform(post("/api/v1/admin/payment-reviews/" + UUID.randomUUID() + "/resolutions")
                        .header("Authorization", bearer(staffId)).contentType(MediaType.APPLICATION_JSON)
                        .content(resolveBody("NO_ACTION", "x")))
                .andExpect(status().isNotFound());
    }
}
