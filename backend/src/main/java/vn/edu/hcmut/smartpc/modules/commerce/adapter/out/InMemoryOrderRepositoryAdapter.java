// Persistence adapter for order storage
package vn.edu.hcmut.smartpc.modules.commerce.adapter.out;

import org.springframework.stereotype.Repository;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.OrderRepository;
import vn.edu.hcmut.smartpc.modules.commerce.domain.Order;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryOrderRepositoryAdapter implements OrderRepository {
    private final Map<UUID, Order> ordersById = new ConcurrentHashMap<>();

    @Override
    public Order save(Order order) {
        if (order.getId() == null) order.setId(UUID.randomUUID());
        ordersById.put(order.getId(), order);
        return order;
    }

    @Override
    public Optional<Order> findById(UUID orderId) { return Optional.ofNullable(ordersById.get(orderId)); }

    @Override
    public List<Order> findByCustomerId(UUID customerId) {
        return ordersById.values().stream().filter(order -> customerId.equals(order.getCustomerId())).toList();
    }

    @Override
    public List<Order> findAll() { return new ArrayList<>(ordersById.values()); }

    public void clearAll() { ordersById.clear(); }
}