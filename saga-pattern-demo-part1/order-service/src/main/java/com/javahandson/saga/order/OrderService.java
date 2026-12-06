package com.javahandson.saga.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    /** A LOCAL transaction that commits immediately in the order DB. */
    @Transactional
    public Order create(CreateOrderRequest request) {
        Order order = repository.save(new Order(
                request.customerId(), request.productId(), request.quantity(), request.amount()));
        log.info("[ORDER] Order #{} created for customer {} -> status PENDING", order.getId(), order.getCustomerId());
        return order;
    }

    /** Last step: everything succeeded. */
    @Transactional
    public Order complete(Long id) {
        Order order = find(id);
        order.changeStatus(OrderStatus.COMPLETED);
        log.info("[ORDER] Order #{} -> COMPLETED", id);
        return order;
    }

    @Transactional(readOnly = true)
    public Order find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order #" + id + " not found"));
    }
}
