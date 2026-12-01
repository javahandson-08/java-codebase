package com.example.shop.event;

import java.time.Instant;

public record CustomerCreatedEvent(Long customerId, String email, Instant createdAt) {
}
