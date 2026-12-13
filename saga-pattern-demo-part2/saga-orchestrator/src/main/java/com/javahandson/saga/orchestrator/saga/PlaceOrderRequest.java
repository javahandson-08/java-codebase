package com.javahandson.saga.orchestrator.saga;

import java.math.BigDecimal;

public record PlaceOrderRequest(String customerId, String productId, int quantity, BigDecimal amount) {
}
