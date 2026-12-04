package com.javahandson.saga.orchestrator.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/** Talks to payment-service (port 8082). */
@Component
public class PaymentClient {

    public record PaymentCommand(Long orderId, BigDecimal amount) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentResponse(Long id, Long orderId, String status, String transactionRef, String refundRef) {}

    private final RestClient restClient;

    public PaymentClient(@Qualifier("paymentRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PaymentResponse collectPayment(Long orderId, BigDecimal amount) {
        return restClient.post().uri("/payments").body(new PaymentCommand(orderId, amount)).retrieve().body(PaymentResponse.class);
    }

    /** Compensation. */
    public PaymentResponse refundPayment(Long orderId) {
        return restClient.post().uri("/payments/{orderId}/refund", orderId).retrieve().body(PaymentResponse.class);
    }
}
