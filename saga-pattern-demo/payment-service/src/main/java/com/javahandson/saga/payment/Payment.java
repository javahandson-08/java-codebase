package com.javahandson.saga.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** One payment per order. The unique constraint is our idempotency key. */
    @Column(unique = true, nullable = false)
    private Long orderId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String transactionRef;
    private String refundRef;
    private Instant createdAt;
    private Instant updatedAt;

    protected Payment() {
        // for JPA
    }

    public Payment(Long orderId, BigDecimal amount) {
        this.orderId = orderId;
        this.amount = amount;
        this.status = PaymentStatus.COMPLETED;
        this.transactionRef = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /** A refund is a NEW business transaction with its own reference - not an undo of the charge. */
    public void refund() {
        this.status = PaymentStatus.REFUNDED;
        this.refundRef = "RFND-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public String getTransactionRef() { return transactionRef; }
    public String getRefundRef() { return refundRef; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
