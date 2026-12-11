package com.example.backend;

import static org.junit.jupiter.api.Assertions.*;

import com.example.backend.dto.order.PlaceOrderRequest;
import com.example.backend.dto.order.ShippingAddress;
import com.example.backend.entity.*;
import com.example.backend.service.CartService;
import com.example.backend.service.OrderService;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Thanh toán một phần giỏ hàng: chỉ các sản phẩm được chọn tạo đơn, phần còn lại ở lại giỏ. */
@SpringBootTest
@Transactional
class PartialCheckoutIntegrationTest {
    private static final ShippingAddress ADDRESS = new ShippingAddress("An", "0900000000", "1 Street", "Ward", "Province");

    @Autowired EntityManager em;
    @Autowired CartService carts;
    @Autowired OrderService orders;

    private Product cheap, pricey, gone;
    private UUID customer;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        var category = new Category(UUID.randomUUID(), "PC-" + suffix, "Partial checkout");
        em.persist(category);
        cheap = product(category, "A", 100_000L, 5);
        pricey = product(category, "B", 300_000L, 5);
        gone = product(category, "C", 50_000L, 5);
        var user = new User(UUID.randomUUID(), "pc-" + suffix + "@example.test", "Customer", "x", Role.CUSTOMER);
        em.persist(user);
        em.persist(new Customer(user, null));
        em.flush();
        customer = user.getId();
        carts.add(customer, cheap.getId(), 2);
        carts.add(customer, pricey.getId(), 1);
        carts.add(customer, gone.getId(), 1);
    }

    private Product product(Category category, String name, long price, int qty) {
        var p = new Product(UUID.randomUUID(), "PC-" + name + "-" + UUID.randomUUID(), name, "Test", null, price, qty, null, category, Map.of());
        em.persist(p);
        return p;
    }

    @Test
    void ordersOnlySelectedLinesAndKeepsTheRestInCart() {
        var preview = orders.preview(customer, List.of(cheap.getId()));
        assertEquals(200_000L, preview.total());
        assertEquals(1, preview.items().size());

        var order = orders.place(customer, new PlaceOrderRequest(ADDRESS, "COD", 200_000L, List.of(cheap.getId())), null);
        assertEquals(200_000L, order.total());
        assertEquals(1, order.items().size());

        var remaining = carts.get(customer);
        assertEquals(2, remaining.items().size());
        assertTrue(remaining.items().stream().noneMatch(i -> i.productId().equals(cheap.getId())));
        assertEquals(350_000L, remaining.total());
        em.flush();
        em.refresh(cheap);
        assertEquals(3, cheap.getQuantity());   // COD trừ kho đúng phần đã mua
    }

    @Test
    void unavailableUnselectedProductDoesNotBlockCheckout() {
        gone.setActive(false);
        em.flush();
        var order = orders.place(customer, new PlaceOrderRequest(ADDRESS, "COD", 500_000L, List.of(cheap.getId(), pricey.getId())), null);
        assertEquals(2, order.items().size());
        assertEquals(List.of(gone.getId()), carts.get(customer).items().stream().map(i -> i.productId()).toList());
    }

    @Test
    void rejectsProductsNotInCartOrEmptySelection() {
        var notInCart = assertThrows(ResponseStatusException.class, () -> orders.place(customer,
                new PlaceOrderRequest(ADDRESS, "COD", 0L, List.of(UUID.randomUUID())), null));
        assertEquals(HttpStatus.BAD_REQUEST, notInCart.getStatusCode());
        var empty = assertThrows(ResponseStatusException.class, () -> orders.preview(customer, List.of()));
        assertEquals(HttpStatus.BAD_REQUEST, empty.getStatusCode());
        assertEquals(3, carts.get(customer).items().size());   // không đổi gì
    }

    @Test
    void wholeCartIsStillTheDefault() {
        var order = orders.place(customer, new PlaceOrderRequest(ADDRESS, "COD", 550_000L), null);
        assertEquals(3, order.items().size());
        assertTrue(carts.get(customer).items().isEmpty());
    }
}
