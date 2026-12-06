package com.javahandson.saga.inventory;

public record ReserveRequest(Long orderId, String productId, int quantity) {
}
