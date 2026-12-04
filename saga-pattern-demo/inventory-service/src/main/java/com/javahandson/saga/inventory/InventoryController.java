package com.javahandson.saga.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public Reservation reserve(@RequestBody ReserveRequest request) {
        return inventoryService.reserve(request);
    }

    @PostMapping("/reservations/{orderId}/release")
    public Reservation release(@PathVariable Long orderId) {
        return inventoryService.release(orderId);
    }

    @GetMapping("/reservations")
    public List<Reservation> reservations() {
        return inventoryService.allReservations();
    }

    @GetMapping("/products")
    public List<Product> products() {
        return inventoryService.allProducts();
    }
}
