package com.javahandson.saga.order;

import java.math.BigDecimal;

public record CreateOrderRequest(String customerId, String productId, int quantity, BigDecimal amount) {
}
