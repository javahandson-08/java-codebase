package com.javahandson.bench;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final Map<String, Payment> store = new ConcurrentHashMap<>();

    public List<Payment> findAll() {
        return new ArrayList<>(store.values());
    }

    public Payment find(String id) {
        Payment p = store.get(id);
        if (p == null) {
            throw new IllegalArgumentException("Unknown payment " + id);
        }
        return p;
    }

    public Payment create(String debtor, String creditor, BigDecimal amount, String currency) {
        Payment p = new Payment(UUID.randomUUID().toString(), debtor, creditor, amount, currency,
                Payment.Status.ACCEPTED, Instant.now());
        store.put(p.id(), p);
        return p;
    }
}
