// Outbound port for Order persistence
package vn.edu.hcmut.smartpc.modules.commerce.application.port.out;

import vn.edu.hcmut.smartpc.modules.commerce.domain.Order;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {
    Order save(Order order);
    Optional<Order> findById(UUID orderId);
    List<Order> findByCustomerId(UUID customerId);
    List<Order> findAll();
}