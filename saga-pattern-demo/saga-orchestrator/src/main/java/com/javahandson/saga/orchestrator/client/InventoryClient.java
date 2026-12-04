package com.javahandson.saga.orchestrator.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Talks to inventory-service (port 8083). */
@Component
public class InventoryClient {

    public record ReserveCommand(Long orderId, String productId, int quantity) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReservationResponse(Long id, Long orderId, String productId, int quantity, String status) {}

    private final RestClient restClient;

    public InventoryClient(@Qualifier("inventoryRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public ReservationResponse reserve(Long orderId, String productId, int quantity) {
        return restClient.post().uri("/inventory/reservations")
                .body(new ReserveCommand(orderId, productId, quantity))
                .retrieve().body(ReservationResponse.class);
    }

    /** Compensation. */
    public ReservationResponse release(Long orderId) {
        return restClient.post().uri("/inventory/reservations/{orderId}/release", orderId)
                .retrieve().body(ReservationResponse.class);
    }
}
