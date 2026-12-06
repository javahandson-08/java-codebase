package com.javahandson.saga.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductRepository products;
    private final ReservationRepository reservations;

    public InventoryService(ProductRepository products, ReservationRepository reservations) {
        this.products = products;
        this.reservations = reservations;
    }

    /** Reserves stock. Fails with 409 CONFLICT when stock is insufficient. */
    @Transactional
    public Reservation reserve(ReserveRequest request) {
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
}
