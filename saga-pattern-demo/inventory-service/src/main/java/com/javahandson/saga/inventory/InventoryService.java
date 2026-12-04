package com.javahandson.saga.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductRepository products;
    private final ReservationRepository reservations;

    public InventoryService(ProductRepository products, ReservationRepository reservations) {
        this.products = products;
        this.reservations = reservations;
    }

    /**
     * Saga forward step. Fails with 409 CONFLICT when stock is insufficient -
     * this is the failure that makes the orchestrator start compensating.
     */
    @Transactional
    public Reservation reserve(ReserveRequest request) {
        Optional<Reservation> existing = reservations.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            log.info("[INVENTORY] Reservation for order #{} already exists (idempotent)", request.orderId());
            return existing.get();
        }

        Product product = products.findById(request.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown product " + request.productId()));

        if (product.getAvailableQuantity() < request.quantity()) {
            log.error("[INVENTORY] FAILED for order #{}: {} requested, only {} of {} available",
                    request.orderId(), request.quantity(), product.getAvailableQuantity(), product.getProductId());
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Out of stock: " + product.getName() + " (" + product.getProductId() + ") requested "
                            + request.quantity() + ", available " + product.getAvailableQuantity());
        }

        product.decrease(request.quantity());
        Reservation reservation = reservations.save(new Reservation(request.orderId(), product.getProductId(), request.quantity()));
        log.info("[INVENTORY] Reserved {} x {} for order #{} (remaining: {})",
                request.quantity(), product.getProductId(), request.orderId(), product.getAvailableQuantity());
        return reservation;
    }

    /** COMPENSATING transaction for "reserve stock": put the units back on the shelf. Idempotent. */
    @Transactional
    public Reservation release(Long orderId) {
        Reservation reservation = reservations.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No reservation for order #" + orderId));
        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            log.info("[INVENTORY] Reservation for order #{} already RELEASED (idempotent no-op)", orderId);
            return reservation;
        }
        Product product = products.findById(reservation.getProductId()).orElseThrow();
        product.increase(reservation.getQuantity());
        reservation.release();
        log.warn("[INVENTORY] COMPENSATION: Released {} x {} for order #{}", reservation.getQuantity(), product.getProductId(), orderId);
        return reservation;
    }

    @Transactional(readOnly = true)
    public List<Product> allProducts() {
        return products.findAll();
    }

    @Transactional(readOnly = true)
    public List<Reservation> allReservations() {
        return reservations.findAll();
    }
}
