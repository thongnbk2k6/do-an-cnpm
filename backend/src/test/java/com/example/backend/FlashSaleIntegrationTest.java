package com.example.backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.dto.order.PlaceOrderRequest;
import com.example.backend.dto.order.ShippingAddress;
import com.example.backend.dto.product.FlashSaleInfo;
import com.example.backend.entity.*;
import com.example.backend.service.CartService;
import com.example.backend.service.OrderService;
import com.example.backend.service.ComboService;
import com.example.backend.service.PCBuildService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Flash sale trên PostgreSQL thật: giá sale trong giỏ / checkout, số suất, giới hạn mỗi khách, trả suất, hết giờ.
 * Mỗi test chạy trong transaction và rollback nên không để lại dữ liệu (kể cả chiến dịch demo bị tạm hủy).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FlashSaleIntegrationTest {
    private static final long PRICE = 1_000_000L;
    private static final long SALE_PRICE = 800_000L;
    private static final ShippingAddress ADDRESS = new ShippingAddress("An", "0900000000", "1 Street", "Ward", "Province");

    @Autowired EntityManager entityManager;
    @Autowired CartService carts;
    @Autowired OrderService orders;
    @Autowired ComboService combos;
    @Autowired PCBuildService builds;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    private Product product;
    private FlashSale sale;
    private FlashSaleItem item;

    @BeforeEach
    void setUp() {
        // DB chỉ cho 1 chiến dịch công bố tại một thời điểm: tạm hủy chiến dịch demo (rollback sau test).
        jdbc.update("update flash_sales set status = 'CANCELLED' where status = 'PUBLISHED'");
        String suffix = UUID.randomUUID().toString();
        var category = new Category(UUID.randomUUID(), "FS-" + suffix, "Flash sale test");
        product = new Product(UUID.randomUUID(), "FS-" + suffix, "Flash Product", "Test", null, PRICE, 10, null, category, Map.of());
        Instant now = Instant.now();
        sale = new FlashSale(UUID.randomUUID(), "Test sale", now.minus(1, ChronoUnit.HOURS), now.plus(1, ChronoUnit.HOURS), null, now);
        sale.setAppearance("SALE", "Banner", null, null, "#E53935", now);
        sale.setStatus(FlashSaleStatus.PUBLISHED, now);
        item = new FlashSaleItem(UUID.randomUUID(), sale, product, SALE_PRICE, 2, 1);
        entityManager.persist(category);
        entityManager.persist(product);
        entityManager.persist(sale);
        entityManager.persist(item);
        entityManager.flush();
    }

    private UUID newCustomer() {
        var user = new User(UUID.randomUUID(), "fs-" + UUID.randomUUID() + "@example.test", "Customer", "x", Role.CUSTOMER);
        entityManager.persist(user);
        entityManager.persist(new Customer(user, null));
        entityManager.flush();
        return user.getId();
    }

    private UUID buy(UUID customerId, long confirmedTotal) {
        carts.add(customerId, product.getId(), 1);
        return orders.place(customerId, new PlaceOrderRequest(ADDRESS, "COD", confirmedTotal), null).orderId();
    }

    private UUID flashItemOf(UUID orderId) {
        entityManager.flush();
        return jdbc.queryForObject("select flash_sale_item_id from order_items where order_id = ?", UUID.class, orderId);
    }

    @Test
    void comboAndBuildPricesFollowSaleQuantityAndExpiry() {
        UUID customer = newCustomer();
        var combo = new Combo("Thử giá", null, "GAMING");
        entityManager.persist(combo);
        var comboItem = new ComboItem(combo, product, 1);
        entityManager.persist(comboItem);
        var build = new PCBuild(entityManager.find(Customer.class, customer), "Thử giá", null);
        entityManager.persist(build);
        var buildItem = new BuildItem(build, product, 1);
        entityManager.persist(buildItem);
        entityManager.flush();

        assertEquals(SALE_PRICE, combos.get(combo.getId()).total());
        assertEquals(SALE_PRICE, builds.get(customer, build.getId()).total());
        assertEquals(PRICE, builds.get(customer, build.getId()).items().getFirst().originalPrice());

        // Giới hạn mỗi khách là 1, nên dòng số lượng 2 dùng giá thường.
        comboItem.setQuantity(2);
        buildItem.setQuantity(2);
        entityManager.flush();
        assertEquals(2 * PRICE, combos.get(combo.getId()).total());
        assertEquals(2 * PRICE, builds.get(customer, build.getId()).total());

        jdbc.update("update flash_sales set ends_at = now() - interval '1 second' where id = ?", sale.getId());
        entityManager.clear();
        assertEquals(2 * PRICE, combos.get(combo.getId()).total());
        assertNull(combos.get(combo.getId()).items().getFirst().flashSale());
    }

    @Test
    void purchaseAndCancellationCreateTransactionalOutboxEvents() {
        UUID orderId = buy(newCustomer(), SALE_PRICE);
        entityManager.flush();
        assertEquals(1, jdbc.queryForObject("select count(*) from flash_sale_outbox where order_id = ?",
                Integer.class, orderId));
        jdbc.update("update customer_orders set status = 'CANCELLED' where id = ?", orderId);
        assertEquals(2, jdbc.queryForObject("select count(*) from flash_sale_outbox where order_id = ?",
                Integer.class, orderId));
    }

    @Test
    void cartAndCheckoutUseSalePriceAndRecordTheSlot() {
        UUID customer = newCustomer();
        CartResponse cart = carts.add(customer, product.getId(), 1);
        CartResponse.Item line = cart.items().getFirst();
        assertEquals(SALE_PRICE, line.price());
        assertEquals(PRICE, line.originalPrice());
        assertTrue(line.flashSale().applied());
        assertEquals(20, line.flashSale().discountPercent());
        assertEquals(SALE_PRICE, cart.total());

        var order = orders.place(customer, new PlaceOrderRequest(ADDRESS, "COD", SALE_PRICE), null);
        assertEquals(SALE_PRICE, order.total());
        assertEquals(item.getId(), flashItemOf(order.orderId()));
        assertEquals(SALE_PRICE, jdbc.queryForObject("select unit_price from order_items where order_id = ?",
                Long.class, order.orderId()));
    }

    @Test
    void secondPurchaseBeyondPerCustomerLimitIsRegularPrice() {
        UUID customer = newCustomer();
        buy(customer, SALE_PRICE);

        CartResponse.Item line = carts.add(customer, product.getId(), 1).items().getFirst();
        assertEquals(PRICE, line.price());
        assertEquals(FlashSaleInfo.LIMIT_REACHED, line.flashSale().reason());

        // Khách gửi tổng tiền theo giá sale cũ → 409, không lén tính giá khác.
        var error = assertThrows(ResponseStatusException.class,
                () -> orders.place(customer, new PlaceOrderRequest(ADDRESS, "COD", SALE_PRICE), null));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());

        UUID regularOrder = orders.place(customer, new PlaceOrderRequest(ADDRESS, "COD", PRICE), null).orderId();
        assertNull(flashItemOf(regularOrder));
    }

    @Test
    void quotaIsNeverExceededAndCancelledOrdersReleaseTheirSlot() {
        UUID first = buy(newCustomer(), SALE_PRICE);
        buy(newCustomer(), SALE_PRICE);

        // Quota 2 đã hết: khách thứ 3 thấy giá thường, lý do SOLD_OUT.
        UUID third = newCustomer();
        CartResponse.Item line = carts.add(third, product.getId(), 1).items().getFirst();
        assertEquals(PRICE, line.price());
        assertEquals(FlashSaleInfo.SOLD_OUT, line.flashSale().reason());
        assertEquals(0, line.flashSale().remaining());

        // Đơn đầu bị hủy → suất tự được trả lại (số đã bán là thuộc tính suy diễn).
        jdbc.update("update customer_orders set status = 'CANCELLED' where id = ?", first);
        entityManager.clear();
        CartResponse.Item again = carts.get(third).items().getFirst();
        assertEquals(SALE_PRICE, again.price());
        assertEquals(1, again.flashSale().remaining());
    }

    @Test
    void expiredSepayReservationDoesNotHoldASlot() {
        UUID customerId = newCustomer();
        Customer customer = entityManager.find(Customer.class, customerId);
        Instant now = Instant.now();
        // Hai đơn SePay giữ hết 2 suất, nhưng đã quá hạn giữ chỗ.
        for (int i = 0; i < 2; i++) {
            var pending = CustomerOrder.pendingSepay(customer, SALE_PRICE, "An", "1", "S", "W", "P",
                    now.minus(1, ChronoUnit.HOURS), now.minusSeconds(60), UUID.randomUUID());
            entityManager.persist(pending);
            entityManager.persist(new OrderItem(pending, 1, product, 1, SALE_PRICE, item));
        }
        entityManager.flush();

        CartResponse.Item line = carts.add(newCustomer(), product.getId(), 1).items().getFirst();
        assertEquals(SALE_PRICE, line.price());
        assertEquals(2, line.flashSale().remaining());
    }

    @Test
    void endedCampaignFallsBackToRegularPriceEverywhere() throws Exception {
        UUID customer = newCustomer();
        mvc.perform(get("/api/v1/flash-sales/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.themeColor").value("#E53935"))
                .andExpect(jsonPath("$.products[0].id").value(product.getId().toString()))
                .andExpect(jsonPath("$.products[0].price").value(PRICE))
                .andExpect(jsonPath("$.products[0].flashSale.salePrice").value(SALE_PRICE));
        mvc.perform(get("/api/v1/products/" + product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flashSale.remaining").value(2));

        // Kết thúc sớm: giờ kết thúc = bây giờ → không còn giá sale ở bất kỳ đâu.
        jdbc.update("update flash_sales set ends_at = now() - interval '1 second' where id = ?", sale.getId());
        entityManager.clear();
        mvc.perform(get("/api/v1/flash-sales/current")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/products/" + product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flashSale").doesNotExist());
        CartResponse.Item line = carts.add(customer, product.getId(), 1).items().getFirst();
        assertEquals(PRICE, line.price());
        assertNull(line.flashSale());
    }
}
