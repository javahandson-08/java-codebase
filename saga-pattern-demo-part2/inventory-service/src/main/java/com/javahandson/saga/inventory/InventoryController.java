package com.javahandson.saga.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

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
}
