package com.javahandson.bench;

import java.math.BigDecimal;
import java.time.Instant;

public record Payment(String id, String debtor, String creditor, BigDecimal amount, String currency,
                      Status status, Instant createdAt) {

    public enum Status { ACCEPTED, SETTLED, REJECTED }
}
