// Outbound port for Cart persistence
package vn.edu.hcmut.smartpc.modules.commerce.application.port.out;

import vn.edu.hcmut.smartpc.modules.commerce.domain.Cart;
import java.util.Optional;
import java.util.UUID;

public interface CartRepository {
    Optional<Cart> findById(UUID cartId);
    Optional<Cart> findByCustomerId(UUID customerId);
    Cart save(Cart cart);
}