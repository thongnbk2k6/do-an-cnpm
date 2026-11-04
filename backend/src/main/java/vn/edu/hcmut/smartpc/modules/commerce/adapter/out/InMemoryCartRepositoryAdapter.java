// Persistence adapter for shopping cart storage
package vn.edu.hcmut.smartpc.modules.commerce.adapter.out;

import org.springframework.stereotype.Repository;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CartRepository;
import vn.edu.hcmut.smartpc.modules.commerce.domain.Cart;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryCartRepositoryAdapter implements CartRepository {
    private final Map<UUID, Cart> cartsById = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> cartIdByCustomerId = new ConcurrentHashMap<>();

    @Override
    public Optional<Cart> findById(UUID cartId) { return Optional.ofNullable(cartsById.get(cartId)); }

    @Override
    public Optional<Cart> findByCustomerId(UUID customerId) {
        UUID cartId = cartIdByCustomerId.get(customerId);
        return cartId != null ? Optional.ofNullable(cartsById.get(cartId)) : Optional.empty();
    }

    @Override
    public Cart save(Cart cart) {
        if (cart.getId() == null) cart.setId(UUID.randomUUID());
        cartsById.put(cart.getId(), cart);
        cartIdByCustomerId.put(cart.getCustomerId(), cart.getId());
        return cart;
    }

    public void clearAll() { cartsById.clear(); cartIdByCustomerId.clear(); }
}