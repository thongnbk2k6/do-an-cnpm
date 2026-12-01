package com.example.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.example.backend.controller.SepayIpnController;
import com.example.backend.dto.order.PlaceOrderRequest;
import com.example.backend.dto.order.ShippingAddress;
import com.example.backend.entity.Category;
import com.example.backend.entity.Customer;
import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.OrderItem;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.PaymentType;
import com.example.backend.entity.Product;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.integration.sepay.SepayRestClient;
import com.example.backend.integration.sepay.SepayWire;
import com.example.backend.repository.PaymentRepository;
import com.example.backend.security.JwtService;
import com.example.backend.service.CartService;
import com.example.backend.service.InventoryService;
import com.example.backend.service.OrderService;
import com.example.backend.service.SepayExpiryJob;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = {
		"app.sepay.enabled=true",
		"app.sepay.merchant-id=fixture-merchant",
		"app.sepay.merchant-secret=fixture-merchant-secret",
		"app.sepay.ipn-secret=" + BackendApplicationTests.IPN_SECRET,
		"app.sepay.return-base-url=https://shop.example.test",
		"app.sepay.reservation-ttl=PT15M"
})
@AutoConfigureMockMvc
class BackendApplicationTests {

	static final String IPN_SECRET = "fixture-ipn-secret";

	@Autowired EntityManager entityManager;
	@Autowired InventoryService inventory;
	@Autowired PaymentRepository payments;
	@Autowired Clock clock;
	@Autowired CartService carts;
	@Autowired OrderService orders;
	@Autowired MockMvc mvc;
	@Autowired JdbcTemplate jdbc;
	@Autowired JwtService jwt;
	@Autowired SepayExpiryJob expiryJob;
	@MockitoBean SepayRestClient gateway;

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
		var customer = new Customer(user, null);
		entityManager.persist(customer);
		entityManager.persist(product);

		var active = CustomerOrder.pendingSepay(customer, 100000L, "An", "123", "Street", "Ward", "Province",
				startedAt, now.plusSeconds(60), UUID.randomUUID());
		var expired = CustomerOrder.pendingSepay(customer, 100000L, "An", "123", "Street", "Ward", "Province",
				startedAt, now, UUID.randomUUID());
		var confirmed = new CustomerOrder(customer, 50000L, "An", "123", "Street", "Ward", "Province", startedAt);
		entityManager.persist(active);
		entityManager.persist(expired);
		entityManager.persist(confirmed);
		entityManager.persist(new OrderItem(active, 1, product, 2));
		entityManager.persist(new OrderItem(expired, 1, product, 2));
		entityManager.persist(new OrderItem(confirmed, 1, product, 1));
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
		entityManager.persist(new Customer(user, null));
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

	@Test
	void sepayIpnAuthenticatesBeforeReadingAndLimitsThePayload() throws Exception {
		mvc.perform(get(SepayIpnController.PATH)).andExpect(status().isUnauthorized());
		mvc.perform(post(SepayIpnController.PATH).contentType(MediaType.APPLICATION_JSON).content("{"))
				.andExpect(status().isUnauthorized());
		sendIpn(IPN_SECRET, "{").andExpect(status().isBadRequest());
		sendIpn(IPN_SECRET, " ".repeat(64 * 1024 + 1)).andExpect(status().isContentTooLarge());
	}

	@Test
	@Transactional
	void sepayIpnAppliesACaptureOnlyOnce() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(15));
		String event = ipnBody(fixture, "ORDER_PAID", "100000");
		sendIpn("incorrect-secret", event).andExpect(status().isUnauthorized());
		assertEquals(PaymentStatus.PENDING, paymentFor(fixture).getStatus());

		sendIpn(IPN_SECRET, event).andExpect(status().isOk());
		reloadEntities();
		sendIpn(IPN_SECRET, event).andExpect(status().isOk());
		reloadEntities();

		assertEquals(OrderStatus.CONFIRMED, entityManager.find(CustomerOrder.class, fixture.orderId()).getStatus());
		assertEquals(3, entityManager.find(Product.class, fixture.productId()).getQuantity());
		Payment payment = paymentFor(fixture);
		assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
		assertTrue(payment.isAppliedToOrder());
		assertEquals(fixture.transactionId(), payment.getProviderTransactionId());
		assertEquals(List.of(payment.getId()), payments.findByOrder_IdOrderByCreatedAtDesc(fixture.orderId())
				.stream().map(Payment::getId).toList());
		assertEquals(List.of(), reviewReasons(payment.getId()));
	}

	@Test
	@Transactional
	void sepayIpnRecordsMismatchAndVoidForReview() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(15));
		String mismatch = ipnBody(fixture, "ORDER_PAID", "99999");
		sendIpn(IPN_SECRET, mismatch).andExpect(status().isOk());
		sendIpn(IPN_SECRET, mismatch).andExpect(status().isOk());
		sendIpn(IPN_SECRET, ipnBody(fixture, "TRANSACTION_VOID", "100000")).andExpect(status().isOk());
		reloadEntities();

		Payment payment = paymentFor(fixture);
		assertEquals(PaymentStatus.PENDING, payment.getStatus());
		assertEquals(OrderStatus.PENDING_PAYMENT, entityManager.find(CustomerOrder.class, fixture.orderId()).getStatus());
		assertEquals(5, entityManager.find(Product.class, fixture.productId()).getQuantity());
		assertEquals(List.of("CAPTURE_MISMATCH", "VOID_REQUIRES_REVIEW"), reviewReasons(payment.getId()));
	}

	@Test
	@Transactional
	void sepayIpnRecordsLateCaptureAndCreatesOnePendingRefund() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(-1));
		expiryJob.expireOrders();
		reloadEntities();
		assertEquals(OrderStatus.CANCELLED, entityManager.find(CustomerOrder.class, fixture.orderId()).getStatus());
		assertEquals(PaymentStatus.EXPIRED, paymentFor(fixture).getStatus());
		assertEquals(Map.of(), inventory.reservedQuantities(List.of(fixture.productId()), clock.instant()));

		String event = ipnBody(fixture, "ORDER_PAID", "100000");
		sendIpn(IPN_SECRET, event).andExpect(status().isOk());
		reloadEntities();
		sendIpn(IPN_SECRET, event).andExpect(status().isOk());
		reloadEntities();

		assertEquals(OrderStatus.CANCELLED, entityManager.find(CustomerOrder.class, fixture.orderId()).getStatus());
		assertEquals(5, entityManager.find(Product.class, fixture.productId()).getQuantity());
		Payment charge = paymentFor(fixture);
		assertEquals(PaymentStatus.SUCCESS, charge.getStatus());
		assertFalse(charge.isAppliedToOrder());
		List<Payment> records = payments.findByOrder_IdOrderByCreatedAtDesc(fixture.orderId());
		assertEquals(2, records.size());
		Payment refund = records.getFirst();
		assertEquals(PaymentType.REFUND, refund.getType());
		assertEquals(PaymentStatus.PENDING, refund.getStatus());
		assertEquals(charge.getAmount(), refund.getAmount());
		assertEquals(charge.getId(), jdbc.queryForObject(
				"select original_payment_id from payments where id = ?", UUID.class, refund.getId()));
		assertEquals(List.of("CAPTURE_NOT_APPLIED"), reviewReasons(charge.getId()));
	}

	@Test
	@Transactional
	void retriesSePayWithSameInvoiceUntilGatewayConfirmsClosure() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(15));
		UUID original = paymentFor(fixture).getId();
		Instant reservedUntil = entityManager.find(CustomerOrder.class, fixture.orderId()).getReservedUntil();
		when(gateway.find(fixture.invoice())).thenReturn(Optional.empty())
				.thenReturn(Optional.of(gatewayOrder(fixture, "AUTHENTICATION_NOT_NEEDED", List.of())));
		when(gateway.closeAndRead(fixture.invoice()))
				.thenReturn(Optional.of(gatewayOrder(fixture, "CANCELED", List.of())));

		retryPayment(fixture, original).andExpect(status().isOk())
				.andExpect(jsonPath("$.paymentId").value(original.toString()))
				.andExpect(jsonPath("$.checkout.action").value("https://pay-sandbox.sepay.vn/v1/checkout/init"));
		retryPayment(fixture, original).andExpect(status().isOk());
		reloadEntities();

		Payment old = paymentFor(fixture);
		Payment replacement = payments.findByOrder_IdAndTypeAndStatus(
				fixture.orderId(), PaymentType.PAYMENT, PaymentStatus.PENDING).orElseThrow();
		assertEquals(PaymentStatus.CANCELLED, old.getStatus());
		assertNotEquals(old.getProviderReference(), replacement.getProviderReference());
		assertEquals(reservedUntil, entityManager.find(CustomerOrder.class, fixture.orderId()).getReservedUntil());
		retryPayment(fixture, original).andExpect(status().isConflict());
		verify(gateway).closeAndRead(fixture.invoice());
	}

	@Test
	@Transactional
	void cancelsUnpaidSepayOrderOnlyAfterTheGatewayConfirmsClosure() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(15));
		when(gateway.find(fixture.invoice()))
				.thenReturn(Optional.of(gatewayOrder(fixture, "AUTHENTICATION_NOT_NEEDED", List.of())));
		when(gateway.closeAndRead(fixture.invoice()))
				.thenReturn(Optional.of(gatewayOrder(fixture, "CANCELLED", List.of())));

		orderAction(fixture, "cancellations", "{}").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.payment.status").value("CANCELLED"));
		reloadEntities();
		orderAction(fixture, "cancellations", "{}").andExpect(status().isOk());

		assertEquals(5, entityManager.find(Product.class, fixture.productId()).getQuantity());
		assertEquals(Map.of(), inventory.reservedQuantities(List.of(fixture.productId()), clock.instant()));
		verify(gateway).closeAndRead(fixture.invoice());
	}

	@Test
	@Transactional
	void keepsOrderPendingWhenClosingIsUncertainAndDoesNotReissueItsForm() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(15));
		UUID paymentId = paymentFor(fixture).getId();
		when(gateway.find(fixture.invoice()))
				.thenReturn(Optional.of(gatewayOrder(fixture, "AUTHENTICATION_NOT_NEEDED", List.of())))
				.thenReturn(Optional.empty());
		when(gateway.closeAndRead(fixture.invoice())).thenReturn(Optional.empty());

		orderAction(fixture, "cancellations", "{}").andExpect(status().isBadGateway());
		reloadEntities();
		retryPayment(fixture, paymentId).andExpect(status().isConflict());
		assertEquals(OrderStatus.PENDING_PAYMENT, entityManager.find(CustomerOrder.class, fixture.orderId()).getStatus());
		assertEquals(PaymentStatus.PENDING, paymentFor(fixture).getStatus());
		assertEquals(1, payments.findByOrder_IdOrderByCreatedAtDesc(fixture.orderId()).size());
	}

	@Test
	@Transactional
	void reconcilesAnApprovedPaymentIfCaptureWinsTheRaceWithCancellation() throws Exception {
		var fixture = pendingSepayOrder(Duration.ofMinutes(15));
		var approved = new SepayWire.Transaction(fixture.transactionId(), "PAYMENT", "APPROVED",
				"VND", "100000", "BANK_TRANSFER");
		when(gateway.find(fixture.invoice()))
				.thenReturn(Optional.of(gatewayOrder(fixture, "AUTHENTICATION_NOT_NEEDED", List.of())));
		when(gateway.closeAndRead(fixture.invoice()))
				.thenReturn(Optional.of(gatewayOrder(fixture, "CAPTURED", List.of(approved))));

		orderAction(fixture, "cancellations", "{}").andExpect(status().isConflict());
		reloadEntities();
		assertEquals(OrderStatus.CONFIRMED, entityManager.find(CustomerOrder.class, fixture.orderId()).getStatus());
		assertTrue(paymentFor(fixture).isAppliedToOrder());
		assertEquals(3, entityManager.find(Product.class, fixture.productId()).getQuantity());
		assertEquals(1, payments.findByOrder_IdOrderByCreatedAtDesc(fixture.orderId()).size());
	}

	private ResultActions retryPayment(SepayIpnFixture fixture, UUID paymentId) throws Exception {
		return orderAction(fixture, "payment-attempts", "{\"previousPaymentId\": \"%s\"}".formatted(paymentId));
	}

	private ResultActions orderAction(SepayIpnFixture fixture, String action, String body) throws Exception {
		String token = jwt.generateAccessToken(entityManager.find(User.class, fixture.userId()));
		return mvc.perform(post("/api/v1/orders/{id}/" + action, fixture.orderId())
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static SepayWire.Order gatewayOrder(SepayIpnFixture fixture, String status,
			List<SepayWire.Transaction> transactions) {
		return new SepayWire.Order("PAY-" + fixture.orderId(), fixture.invoice(),
				status, "VND", "100000.00", transactions);
	}

	private SepayIpnFixture pendingSepayOrder(Duration remaining) {
		Instant now = clock.instant();
		String suffix = UUID.randomUUID().toString();
		var category = new Category(UUID.randomUUID(), "T-" + suffix, "IPN test");
		var user = new User(UUID.randomUUID(), suffix + "@example.test", "Customer", "test", Role.CUSTOMER);
		var product = new Product(UUID.randomUUID(), "TEST-" + suffix, "Test Product", "Test",
				null, 50000L, 5, null, category, Map.of());
		entityManager.persist(category);
		entityManager.persist(user);
		var customer = new Customer(user, null);
		entityManager.persist(customer);
		entityManager.persist(product);
		var order = CustomerOrder.pendingSepay(customer, 100000L, "An", "123", "Street", "Ward", "Province",
				now.minus(Duration.ofMinutes(5)), now.plus(remaining), UUID.randomUUID());
		entityManager.persist(order);
		entityManager.persist(new OrderItem(order, 1, product, 2));
		var payment = Payment.pendingSepay(order, order.getCreatedAt());
		payments.save(payment);
		reloadEntities();
		return new SepayIpnFixture(user.getId(), order.getId(), product.getId(), payment.getProviderReference(),
				UUID.randomUUID().toString());
	}

	private void reloadEntities() {
		entityManager.flush();
		entityManager.clear();
	}

	private Payment paymentFor(SepayIpnFixture fixture) {
		return payments.findByProviderReference(fixture.invoice()).orElseThrow();
	}

	private List<String> reviewReasons(UUID paymentId) {
		return jdbc.queryForList("select reason from payment_reviews where payment_id = ? order by reason",
				String.class, paymentId);
	}

	private ResultActions sendIpn(String secret, String event) throws Exception {
		return mvc.perform(post(SepayIpnController.PATH).contentType(MediaType.APPLICATION_JSON)
				.header("X-Secret-Key", secret).content(event));
	}

	private static String ipnBody(SepayIpnFixture fixture, String eventType, String transactionAmount) {
		return """
				{
				  "notification_type": "%s",
				  "order": {
				    "order_id": "PAY-%s", "order_status": "CAPTURED", "order_currency": "VND",
				    "order_amount": "100000.00", "order_invoice_number": "%s", "custom_data": []
				  },
				  "transaction": {
				    "id": "%s", "transaction_id": "unused-display-code", "transaction_type": "PAYMENT",
				    "transaction_status": "APPROVED", "transaction_currency": "VND",
				    "transaction_amount": "%s", "payment_method": "BANK_TRANSFER"
				  },
				  "customer": null
				}
				""".formatted(eventType, fixture.orderId(), fixture.invoice(), fixture.transactionId(), transactionAmount);
	}

	private record SepayIpnFixture(UUID userId, UUID orderId, UUID productId, String invoice, String transactionId) {}
}
