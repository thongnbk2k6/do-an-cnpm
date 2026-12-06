package com.example.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.backend.entity.*;
import com.example.backend.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminFlashSaleIntegrationTest {
    private static final String BASE = "/api/v1/admin/flash-sales";
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbc;
    private String token;
    private Product product;

    @BeforeEach
    void setUp() {
        jdbc.update("update flash_sales set status = 'CANCELLED' where status = 'PUBLISHED'");
        token = staff(Set.of(StaffPermission.FLASH_SALE_MANAGE));
        UUID id = UUID.randomUUID();
        Category category = new Category(id, "FS-" + id, "Linh kiện");
        em.persist(category);
        product = new Product(id, "SALE-" + id, "CPU", "Test", null, 200, 2, null, category);
        em.persist(product);
        em.flush();
    }

    private String staff(Set<String> permissions) {
        var actor = new User(UUID.randomUUID(), UUID.randomUUID() + "@example.test", "Nhân viên", "x", Role.STAFF);
        em.persist(actor);
        em.persist(new Staff(actor, permissions));
        em.flush();
        return "Bearer " + jwt.generateAccessToken(actor);
    }

    private String body(Instant start) {
        return """
                {"name":"Sale CPU","startsAt":"%s","endsAt":"%s","items":[
                {"productId":"%s","salePrice":100,"quota":3,"perCustomerLimit":1}]}
                """.formatted(start, start.plusSeconds(7200), product.getId());
    }

    private String draft(Instant start) throws Exception {
        String json = mvc.perform(post(BASE).header("Authorization", token).contentType("application/json").content(body(start)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.warnings.length()").value(1))
                .andExpect(jsonPath("$.campaign.phase").value("DRAFT")).andReturn().getResponse().getContentAsString();
        return BASE + "/" + JsonPath.read(json, "$.campaign.id");
    }

    @Test
    void publishAndEndUpdatesStorefront() throws Exception {
        String path = draft(Instant.now().minusSeconds(60));
        mvc.perform(post(path + "/publish").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.campaign.phase").value("LIVE"));
        mvc.perform(get(BASE).param("status","LIVE").header("Authorization", token))
                .andExpect(jsonPath("$[0].quota").value(3)).andExpect(jsonPath("$[0].productCount").value(1));
        mvc.perform(get("/api/v1/flash-sales/current")).andExpect(status().isOk());
        mvc.perform(put(path).header("Authorization", token).contentType("application/json").content(body(Instant.now())))
                .andExpect(status().isConflict());
        mvc.perform(post(path + "/end").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.campaign.phase").value("ENDED"));
        mvc.perform(get("/api/v1/flash-sales/current")).andExpect(status().isNoContent());
    }

    @Test
    void overlappingPublicationsExplainTheConflict() throws Exception {
        Instant start = Instant.now().plusSeconds(600);
        String first = draft(start);
        String second = draft(start);
        mvc.perform(post(first + "/publish").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(post(second + "/publish").header("Authorization", token)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Lịch trùng với một chiến dịch đã công bố."));
    }

    @Test
    void adjacentSchedulesCanPublishAndScheduledCanCancel() throws Exception {
        Instant start = Instant.now().plusSeconds(600);
        String first = draft(start);
        String next = draft(start.plusSeconds(7200));
        mvc.perform(post(first + "/publish").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(post(next + "/publish").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(post(first + "/end").header("Authorization", token)).andExpect(status().isConflict());
        mvc.perform(post(first + "/cancel").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.campaign.phase").value("CANCELLED"));
    }

    @Test
    void draftCanReplaceItemsAndBeDeleted() throws Exception {
        Instant start = Instant.now();
        String path = draft(start);
        String empty = body(start).replaceAll("(?s)\\[.*?\\]", "[]");
        mvc.perform(put(path).header("Authorization", token).contentType("application/json").content(empty))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(post(path + "/publish").header("Authorization", token)).andExpect(status().isBadRequest());
        mvc.perform(delete(path).header("Authorization", token)).andExpect(status().isNoContent());
        mvc.perform(get(path).header("Authorization", token)).andExpect(status().isNotFound());
    }

    @Test
    void reportsCountActiveReservationsAndUseOrderLinePrices() throws Exception {
        Instant now = Instant.now();
        String path = draft(now.minusSeconds(300));
        mvc.perform(post(path + "/publish").header("Authorization", token)).andExpect(status().isOk());
        UUID saleId = UUID.fromString(path.substring(BASE.length() + 1));
        var item = em.createQuery("from FlashSaleItem i where i.flashSale.id = :id", FlashSaleItem.class)
                .setParameter("id", saleId).getSingleResult();
        var user = new User(UUID.randomUUID(), UUID.randomUUID() + "@example.test", "Khách", "x", Role.CUSTOMER);
        em.persist(user);
        var customer = new Customer(user, null);
        em.persist(customer);
        var paid = new CustomerOrder(customer, 100, "An", "1", "S", "W", "P", now);
        var held = CustomerOrder.pendingSepay(customer, 100, "An", "1", "S", "W", "P",
                now.minusSeconds(120), now.plusSeconds(600), UUID.randomUUID());
        var expired = CustomerOrder.pendingSepay(customer, 100, "An", "1", "S", "W", "P",
                now.minusSeconds(120), now.minusSeconds(30), UUID.randomUUID());
        for (var order : java.util.List.of(paid, held, expired)) {
            em.persist(order);
            em.persist(new OrderItem(order, 1, product, 1, 100, item));
        }
        product.setPrice(300);
        em.flush();
        mvc.perform(get(path).header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.campaign.sold").value(2)).andExpect(jsonPath("$.campaign.held").value(1))
                .andExpect(jsonPath("$.campaign.orderCount").value(3)).andExpect(jsonPath("$.items[0].revenue").value(300));
        jdbc.update("update customer_orders set status = 'CANCELLED' where id = ?", expired.getId());
        mvc.perform(get(BASE).param("status", "LIVE").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].revenue").value(200)).andExpect(jsonPath("$[0].orderCount").value(2));
    }

    @Test
    void publishChecksCurrentProductPrice() throws Exception {
        String path = draft(Instant.now());
        product.setPrice(80);
        mvc.perform(post(path + "/publish").header("Authorization", token)).andExpect(status().isBadRequest());
    }

    @Test
    void staffWithoutPermissionCannotReadOrWrite() throws Exception {
        String restricted = staff(Set.of());
        mvc.perform(get(BASE + "/access").header("Authorization", restricted))
                .andExpect(status().isOk()).andExpect(jsonPath("$.canManage").value(false));
        mvc.perform(get(BASE).header("Authorization", restricted)).andExpect(status().isForbidden());
        mvc.perform(post(BASE).header("Authorization", restricted).contentType("application/json")
                .content(body(Instant.now()))).andExpect(status().isForbidden());
    }
}
