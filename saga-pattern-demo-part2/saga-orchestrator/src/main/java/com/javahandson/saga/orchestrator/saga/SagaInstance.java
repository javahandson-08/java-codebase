package com.javahandson.saga.orchestrator.saga;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The SAGA STATE: what was requested, which IDs each service returned,
 * where the saga currently is, and a full log of forward steps and compensations.
 * It is saved after every step, so if the orchestrator crashes we know exactly what to undo.
 */
@Entity
public class SagaInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long sagaId;

    // ---- the original request ----
    private String customerId;
    private String productId;
    private int quantity;
    private BigDecimal amount;

    // ---- data produced by the participants (needed for compensations) ----
    private Long orderId;
    private String paymentTransactionRef;
    private Long reservationId;

    @Enumerated(EnumType.STRING)
    private SagaStatus status;

    @Column(length = 1000)
    private String failureReason;

    private Instant startedAt;
    private Instant finishedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "saga_step_log", joinColumns = @JoinColumn(name = "saga_id"))
    @OrderColumn(name = "seq")
    private List<SagaStepLog> steps = new ArrayList<>();

    protected SagaInstance() {
        // for JPA
    }

    public static SagaInstance start(PlaceOrderRequest request) {
        SagaInstance saga = new SagaInstance();
        saga.customerId = request.customerId();
        saga.productId = request.productId();
        saga.quantity = request.quantity();
        saga.amount = request.amount();
        saga.status = SagaStatus.STARTED;
        saga.startedAt = Instant.now();
        return saga;
    }

    public void log(String step, SagaStepLog.Phase phase, SagaStepLog.Outcome outcome, String message) {
        steps.add(new SagaStepLog(step, phase, outcome, message));
    }

    public void startCompensating(String reason) {
        this.status = SagaStatus.COMPENSATING;
        this.failureReason = reason;
    }

    public void finish(SagaStatus finalStatus) {
        this.status = finalStatus;
        this.finishedAt = Instant.now();
    }

    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public void setPaymentTransactionRef(String ref) { this.paymentTransactionRef = ref; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }

    public Long getSagaId() { return sagaId; }
    public String getCustomerId() { return customerId; }
    public String getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getAmount() { return amount; }
    public Long getOrderId() { return orderId; }
    public String getPaymentTransactionRef() { return paymentTransactionRef; }
    public Long getReservationId() { return reservationId; }
    public SagaStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public List<SagaStepLog> getSteps() { return steps; }
}
