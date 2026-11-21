package com.example.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.backend.dto.order.PlaceOrderRequest;
import com.example.backend.dto.order.ShippingAddress;
import com.example.backend.entity.Category;
import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.OrderItem;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.Product;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.repository.PaymentRepository;
import com.example.backend.service.CartService;
import com.example.backend.service.InventoryService;
import com.example.backend.service.OrderService;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = {
		"app.sepay.enabled=true",
		"app.sepay.merchant-id=fixture-merchant",
		"app.sepay.merchant-secret=fixture-merchant-secret",
		"app.sepay.ipn-secret=fixture-ipn-secret",
		"app.sepay.return-base-url=https://shop.example.test",
		"app.sepay.reservation-ttl=PT15M"
})
class BackendApplicationTests {

	@Autowired EntityManager entityManager;
	@Autowired InventoryService inventory;
	@Autowired PaymentRepository payments;
	@Autowired Clock clock;
	@Autowired CartService carts;
	@Autowired OrderService orders;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void countsOnlyUnexpiredPendingOrdersAndPersistsPaymentForItsOrder() {
		Instant now = Instant.parse("2026-11-20T08:00:00Z");
		Instant startedAt = now.minusSeconds(60);
		String suffix = UUID.randomUUID().toString();
		var category = new Category(UUID.randomUUID(), "T-" + suffix, "Reservation test");
		var user = new User(UUID.randomUUID(), suffix + "@example.test", "Customer", "test", Role.CUSTOMER);
		var product = new Product(UUID.randomUUID(), "TEST-" + suffix, "Test Product", "Test",
				null, 50000L, 5, null, category, Map.of());
		entityManager.persist(category);
		entityManager.persist(user);
		entityManager.persist(product);

		var active = CustomerOrder.pendingSepay(user, 100000L, "An", "123", "Street", "Ward", "Province",
				startedAt, now.plusSeconds(60), UUID.randomUUID());
		var expired = CustomerOrder.pendingSepay(user, 100000L, "An", "123", "Street", "Ward", "Province",
				startedAt, now, UUID.randomUUID());
		var confirmed = new CustomerOrder(user, 50000L, "An", "123", "Street", "Ward", "Province", startedAt);
		entityManager.persist(active);
		entityManager.persist(expired);
		entityManager.persist(confirmed);
		entityManager.persist(new OrderItem(active, product, 2));
		entityManager.persist(new OrderItem(expired, product, 2));
		entityManager.persist(new OrderItem(confirmed, product, 1));
		var payment = Payment.pendingSepay(active, startedAt);
		payments.saveAndFlush(payment);
		entityManager.clear();

		var held = inventory.reservedQuantities(List.of(product.getId()), now);
		assertEquals(Map.of(product.getId(), 2L), held);
		assertEquals(3, inventory.availableQuantity(product, held));
		var persistedPayment = payments.findByProviderReference(payment.getProviderReference()).orElseThrow();
		assertEquals(payment.getId(), persistedPayment.getId());
		assertEquals(PaymentStatus.PENDING, persistedPayment.getStatus());
		assertEquals(List.of(payment.getId()),
				payments.findByOrder_IdOrderByCreatedAtDesc(active.getId()).stream().map(Payment::getId).toList());
	}

	@Test
	@Transactional
	void sepayCheckoutReservesStockAndReplaysTheStoredOrder() {
		String suffix = UUID.randomUUID().toString();
		var category = new Category(UUID.randomUUID(), "T-" + suffix, "Checkout test");
		var user = new User(UUID.randomUUID(), suffix + "@example.test", "Customer", "test", Role.CUSTOMER);
		var product = new Product(UUID.randomUUID(), "TEST-" + suffix, "Test Product", "Test",
				null, 50000L, 5, null, category, Map.of());
		entityManager.persist(category);
		entityManager.persist(user);
		entityManager.persist(product);
		entityManager.flush();
		carts.add(user.getId(), product.getId(), 2);

		UUID key = UUID.randomUUID();
		var address = new ShippingAddress("An", "123", "Street", "Ward", "Province");
		var request = new PlaceOrderRequest(address, "SEPAY", 100000L);
		var created = orders.place(user.getId(), request, key);
		assertEquals(OrderStatus.PENDING_PAYMENT, created.status());
		assertEquals(created.createdAt().plus(Duration.ofMinutes(15)), created.reservedUntil());
		assertEquals(PaymentStatus.PENDING, created.payment().status());
		assertEquals(100000L, created.payment().amount());
		assertFalse(created.payment().appliedToOrder());
		assertNotNull(created.checkout());
		entityManager.flush();
		entityManager.clear();

		assertTrue(carts.get(user.getId()).items().isEmpty());
		assertEquals(5, entityManager.find(Product.class, product.getId()).getQuantity());
		assertEquals(Map.of(product.getId(), 2L), inventory.reservedQuantities(List.of(product.getId()), clock.instant()));
		assertEquals(List.of(created.payment().paymentId()),
				payments.findByOrder_IdOrderByCreatedAtDesc(created.orderId()).stream().map(Payment::getId).toList());

		var replay = orders.place(user.getId(), request, key);
		assertEquals(created.orderId(), replay.orderId());
		assertEquals(created.payment(), replay.payment());
		assertNull(replay.checkout());
		assertEquals(replay, orders.get(user.getId(), created.orderId()));
		assertEquals(replay, orders.getAdmin(created.orderId()));
		assertEquals(1, orders.list(user.getId(), 0, 10).items().size());

		var changedRequest = new PlaceOrderRequest(address, "SEPAY", 150000L);
		var error = assertThrows(ResponseStatusException.class, () -> orders.place(user.getId(), changedRequest, key));
		assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
		assertEquals("Idempotency-Key was already used with different checkout data", error.getReason());
	}
}
