package com.javahandson.saga.payment;

import java.math.BigDecimal;

public record PaymentRequest(Long orderId, BigDecimal amount) {
}
