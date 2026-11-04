// Application service managing shopping cart operations and PC build imports
package vn.edu.hcmut.smartpc.modules.commerce.application;

import org.springframework.stereotype.Service;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CartRepository;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CatalogPort;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CatalogPort.ProductSnapshot;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.PcBuilderPort;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.PcBuilderPort.BuildItemSnapshot;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.PcBuilderPort.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.commerce.domain.Cart;
import vn.edu.hcmut.smartpc.modules.commerce.domain.CartItem;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CartService {
    private final CartRepository cartRepository;
    private final CatalogPort catalogPort;
    private final PcBuilderPort pcBuilderPort;

    public CartService(CartRepository cartRepository, CatalogPort catalogPort, PcBuilderPort pcBuilderPort) {
        this.cartRepository = cartRepository;
        this.catalogPort = catalogPort;
        this.pcBuilderPort = pcBuilderPort;
    }

    public record CartLineView(UUID itemId, UUID productId, String sku, String productName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal, boolean available) {}
    public record CartView(UUID cartId, UUID customerId, List<CartLineView> items, BigDecimal subtotal, OffsetDateTime updatedAt) {}

    public CartView getCart(UUID customerId) {
        return buildCartView(getOrCreateCart(customerId));
    }

    public CartView updateItemQuantity(UUID customerId, UUID itemId, int quantity) {
        Cart cart = getOrCreateCart(customerId);
        cart.updateItemQuantity(itemId, quantity);
        return buildCartView(cartRepository.save(cart));
    }

    public CartView removeItem(UUID customerId, UUID itemId) {
        Cart cart = getOrCreateCart(customerId);
        cart.removeItem(itemId);
        return buildCartView(cartRepository.save(cart));
    }

    public CartView addBuildToCart(UUID customerId, UUID buildId) {
        BuildSnapshot build = pcBuilderPort.findBuildById(buildId).orElseThrow(() -> new IllegalArgumentException("PC build not found: " + buildId));
        if (build.customerId() != null && !build.customerId().equals(customerId)) throw new SecurityException("Access denied to PC build");
        if (!build.complete() || !build.valid()) throw new IllegalStateException("Cannot add incomplete build");

        Set<UUID> productIds = build.items().stream().map(BuildItemSnapshot::productId).collect(Collectors.toSet());
        Map<UUID, ProductSnapshot> products = catalogPort.findProductsByIds(productIds);
        Cart cart = getOrCreateCart(customerId);
        
        int addedCount = 0;
        for (BuildItemSnapshot buildItem : build.items()) {
            ProductSnapshot product = products.get(buildItem.productId());
            if (product != null && product.active() && product.availableQuantity() >= buildItem.quantity()) {
                cart.addItem(buildItem.productId(), buildItem.quantity());
                addedCount++;
            }
        }
        if (addedCount == 0) throw new IllegalStateException("No available components to add");
        return buildCartView(cartRepository.save(cart));
    }

    private Cart getOrCreateCart(UUID customerId) {
        return cartRepository.findByCustomerId(customerId).orElseGet(() -> cartRepository.save(Cart.builder().id(UUID.randomUUID()).customerId(customerId).updatedAt(OffsetDateTime.now()).build()));
    }

    private CartView buildCartView(Cart cart) {
        Set<UUID> productIds = cart.getItems().stream().map(CartItem::getProductId).collect(Collectors.toSet());
        Map<UUID, ProductSnapshot> products = productIds.isEmpty() ? Map.of() : catalogPort.findProductsByIds(productIds);
        Map<UUID, BigDecimal> activePrices = new HashMap<>();
        List<CartLineView> lineViews = new ArrayList<>();

        for (CartItem item : cart.getItems()) {
            ProductSnapshot product = products.get(item.getProductId());
            boolean available = product != null && product.active() && product.availableQuantity() >= item.getQuantity();
            BigDecimal unitPrice = product != null ? product.price() : BigDecimal.ZERO;
            if (available) activePrices.put(item.getProductId(), unitPrice);

            BigDecimal lineTotal = available ? unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())) : BigDecimal.ZERO;
            lineViews.add(new CartLineView(item.getId(), item.getProductId(), product != null ? product.sku() : "UNKNOWN", product != null ? product.name() : "Unavailable Product", item.getQuantity(), unitPrice, lineTotal, available));
        }
        return new CartView(cart.getId(), cart.getCustomerId(), lineViews, cart.calculateSubtotal(activePrices), cart.getUpdatedAt());
    }
}