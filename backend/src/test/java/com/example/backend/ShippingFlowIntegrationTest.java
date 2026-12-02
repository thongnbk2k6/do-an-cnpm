package com.example.backend;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.dto.order.ReceiptConfirmation;
import com.example.backend.entity.*;
import com.example.backend.security.JwtService;
import com.example.backend.service.OrderService;
import com.example.backend.service.ShipmentService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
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

/** Luồng giao hàng chạy trên PostgreSQL thật; mỗi test rollback nên không để lại dữ liệu. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShippingFlowIntegrationTest {
    @Autowired EntityManager entityManager;
    @Autowired ShipmentService shipments;
    @Autowired OrderService orders;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;

    private String bearer(UUID userId) {
        return "Bearer " + jwt.generateAccessToken(entityManager.find(User.class, userId));
    }

    @Test
    void staffDrivesShipmentThroughApiAndCustomerConfirmsReceipt() throws Exception {
        UUID orderId = processingCodOrder();
        String staff = bearer(staffId), customer = bearer(customerId);
        String shipmentsUrl = "/api/v1/admin/orders/" + orderId + "/shipments";
        String syncUrl = "/api/v1/admin/orders/" + orderId + "/delivery-syncs";

        // Khách không gọi được API vận chuyển của admin.
        mvc.perform(post(syncUrl).header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"event\":\"PICKED_UP\"}")).andExpect(status().isForbidden());
        // Thiếu mã vận đơn hoặc event không hợp lệ → 400.
        mvc.perform(post(shipmentsUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content("{\"carrier\":\"GHN\",\"trackingNumber\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(post(syncUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isBadRequest());

        mvc.perform(post(shipmentsUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carrier\":\"GHN\",\"trackingNumber\":\"GHN-API-1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY_TO_SHIP"))
                .andExpect(jsonPath("$.shipment.trackingNumber").value("GHN-API-1"))
                .andExpect(jsonPath("$.shipment.status").value("PENDING"));
        // Giao khi chưa lấy hàng → 409.
        mvc.perform(post(syncUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content("{\"event\":\"DELIVERED\"}")).andExpect(status().isConflict());
        mvc.perform(post(syncUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"event\":\"PICKED_UP\"}"))
                .andExpect(jsonPath("$.status").value("SHIPPING"))
                .andExpect(jsonPath("$.shipment.shippedAt").exists());
        mvc.perform(post(syncUrl).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"event\":\"DELIVERED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveredAt").exists());

        // Khách thấy thông tin vận đơn và xác nhận đã nhận hàng.
        mvc.perform(get("/api/v1/orders/" + orderId).header("Authorization", customer))
                .andExpect(jsonPath("$.shipment.carrier").value("GHN"))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
        mvc.perform(post("/api/v1/orders/" + orderId + "/receipt-confirmations").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").exists());

        mvc.perform(get("/api/v1/admin/notifications/receipt-confirmations").header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.orderId == '" + orderId + "')]").exists());
    }

    private UUID customerId;
    private UUID staffId;
    private UUID productId;

    /** Đơn COD ở PROCESSING với 2 sản phẩm, kho còn 5. */
    private UUID processingCodOrder() {
        String suffix = UUID.randomUUID().toString();
        var category = new Category(UUID.randomUUID(), "T-" + suffix, "Shipping test");
        var product = new Product(UUID.randomUUID(), "SHIP-" + suffix, "Test Product", "Test",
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

        var order = new CustomerOrder(customer, 100000L, "An", "123", "Street", "Ward", "Province", Instant.now());
        order.transitionTo(OrderStatus.PROCESSING);
        entityManager.persist(order);
        entityManager.persist(new OrderItem(order, 1, product, 2));
        entityManager.persist(Payment.cashOnDelivery(order, Instant.now()));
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

    private String codPaymentStatus(UUID orderId) {
        return jdbc.queryForObject("select status from payments where order_id = ? and type = 'PAYMENT'",
                String.class, orderId);
    }

    @Test
    void codOrderIsDeliveredConfirmedByCustomerAndReportedToAdmin() {
        Instant startedAt = Instant.now().minusSeconds(1);
        UUID orderId = processingCodOrder();

        shipments.create(staffId, orderId, "GHN", "GHN-" + orderId);
        shipments.pickup(staffId, orderId);
        shipments.deliver(staffId, orderId);
        assertEquals("DELIVERED", orderStatus(orderId));
        assertEquals("SUCCESS", codPaymentStatus(orderId));
        assertNotNull(jdbc.queryForObject("select delivered_at from customer_orders where id = ?",
                Instant.class, orderId));

        orders.confirmReceipt(customerId, orderId);
        assertEquals("COMPLETED", orderStatus(orderId));
        assertEquals("DELIVERED", jdbc.queryForObject(
                "select status from shipments where order_id = ?", String.class, orderId));
        assertEquals(java.util.List.of("READY_TO_SHIP", "SHIPPING", "DELIVERED", "COMPLETED"),
                jdbc.queryForList("select new_status from order_status_history where order_id = ? order by created_at",
                        String.class, orderId));

        var notices = orders.recentReceiptConfirmations(startedAt, 100);
        assertTrue(notices.stream().map(ReceiptConfirmation::orderId).anyMatch(orderId::equals));
    }

    @Test
    void returnedCodOrderPutsStockBackAndCancelsPayment() {
        UUID orderId = processingCodOrder();

        shipments.create(staffId, orderId, "GHN", "GHN-" + orderId);
        shipments.pickup(staffId, orderId);
        shipments.fail(staffId, orderId);
        shipments.receiveReturn(staffId, orderId);

        assertEquals("RETURNED", orderStatus(orderId));
        assertEquals("CANCELLED", codPaymentStatus(orderId));
        assertEquals(7, jdbc.queryForObject("select stock_quantity from products where id = ?",
                Integer.class, productId));
        assertEquals(1, jdbc.queryForObject("select failed_attempts from shipments where order_id = ?",
                Integer.class, orderId));
    }

    @Test
    void overdueDeliveredOrderIsFoundForAutoCompletion() {
        UUID orderId = processingCodOrder();
        shipments.create(staffId, orderId, "GHN", "GHN-" + orderId);
        shipments.pickup(staffId, orderId);
        shipments.deliver(staffId, orderId);
        entityManager.flush();

        Instant future = Instant.now().plusSeconds(60);
        assertTrue(orders.overdueDeliveredIds(future, 1000).contains(orderId));
        assertFalse(orders.overdueDeliveredIds(Instant.now().minusSeconds(3600), 1000).contains(orderId));

        assertTrue(orders.autoComplete(orderId, future));
        assertEquals("COMPLETED", orderStatus(orderId));
        // Do hệ thống hoàn tất nên không xuất hiện trong thông báo "khách xác nhận".
        assertTrue(orders.recentReceiptConfirmations(Instant.now().minusSeconds(60), 100).stream()
                .noneMatch(n -> n.orderId().equals(orderId)));
    }
}
