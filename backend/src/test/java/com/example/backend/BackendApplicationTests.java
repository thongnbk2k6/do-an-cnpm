package com.example.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.backend.entity.Category;
import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.OrderItem;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.Product;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.repository.PaymentRepository;
import com.example.backend.service.InventoryService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class BackendApplicationTests {

	@Autowired EntityManager entityManager;
	@Autowired InventoryService inventory;
	@Autowired PaymentRepository payments;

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
				startedAt, now.plusSeconds(60));
		var expired = CustomerOrder.pendingSepay(user, 100000L, "An", "123", "Street", "Ward", "Province",
				startedAt, now);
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

}
