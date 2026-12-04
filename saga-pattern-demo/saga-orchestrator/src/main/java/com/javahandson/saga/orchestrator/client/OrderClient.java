package com.javahandson.saga.orchestrator.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/** Talks to order-service (port 8081). */
@Component
public class OrderClient {

    public record CreateOrderCommand(String customerId, String productId, int quantity, BigDecimal amount) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OrderResponse(Long id, String status) {}

    private final RestClient restClient;

    public OrderClient(@Qualifier("orderRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public OrderResponse createOrder(CreateOrderCommand command) {
        return restClient.post().uri("/orders").body(command).retrieve().body(OrderResponse.class);
    }

    public OrderResponse completeOrder(Long orderId) {
        return restClient.put().uri("/orders/{id}/complete", orderId).retrieve().body(OrderResponse.class);
    }

    /** Compensation. */
    public OrderResponse cancelOrder(Long orderId) {
        return restClient.put().uri("/orders/{id}/cancel", orderId).retrieve().body(OrderResponse.class);
    }
}
