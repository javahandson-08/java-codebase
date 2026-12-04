package com.javahandson.saga.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    /** Saga forward step: a LOCAL transaction that commits immediately in the order DB. */
    @Transactional
    public Order create(CreateOrderRequest request) {
        Order order = repository.save(new Order(
                request.customerId(), request.productId(), request.quantity(), request.amount()));
        log.info("[ORDER] Order #{} created for customer {} -> status PENDING", order.getId(), order.getCustomerId());
        return order;
    }

    /** Final saga step: everything succeeded. */
    @Transactional
    public Order complete(Long id) {
        Order order = find(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order #" + id + " is CANCELLED and cannot be completed");
        }
        order.changeStatus(OrderStatus.COMPLETED);
        log.info("[ORDER] Order #{} -> COMPLETED", id);
        return order;
    }

    /**
     * COMPENSATING transaction for "create order".
     * We do NOT delete the row (this is not a rollback) - we record a new business state: CANCELLED.
     * Idempotent: cancelling an already cancelled order is a no-op, so the orchestrator can retry safely.
     */
    @Transactional
    public Order cancel(Long id) {
        Order order = find(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            log.info("[ORDER] Order #{} already CANCELLED (idempotent no-op)", id);
            return order;
        }
        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order #" + id + " is COMPLETED and cannot be cancelled");
        }
        order.changeStatus(OrderStatus.CANCELLED);
        log.warn("[ORDER] COMPENSATION: Order #{} -> CANCELLED", id);
        return order;
    }

    @Transactional(readOnly = true)
    public Order find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order #" + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return repository.findAll();
    }
}
