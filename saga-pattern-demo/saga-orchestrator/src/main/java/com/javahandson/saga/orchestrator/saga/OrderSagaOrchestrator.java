package com.javahandson.saga.orchestrator.saga;

import com.javahandson.saga.orchestrator.client.InventoryClient;
import com.javahandson.saga.orchestrator.client.OrderClient;
import com.javahandson.saga.orchestrator.client.PaymentClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import static com.javahandson.saga.orchestrator.saga.SagaStepLog.Outcome.FAILED;
import static com.javahandson.saga.orchestrator.saga.SagaStepLog.Outcome.SUCCESS;
import static com.javahandson.saga.orchestrator.saga.SagaStepLog.Phase.COMPENSATION;
import static com.javahandson.saga.orchestrator.saga.SagaStepLog.Phase.FORWARD;

/**
 * ORCHESTRATION-BASED SAGA for "place an order".
 *
 * <pre>
 *  Forward:       CREATE_ORDER -> PROCESS_PAYMENT -> RESERVE_INVENTORY -> COMPLETE_ORDER
 *  Compensations: CANCEL_ORDER <- REFUND_PAYMENT  <- RELEASE_INVENTORY
 * </pre>
 *
 * If step N fails, the compensations of steps N-1 ... 1 run in REVERSE order.
 * Note: the failed step itself is not compensated - its local transaction never committed.
 */
@Service
public class OrderSagaOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(OrderSagaOrchestrator.class);

    private final SagaRepository sagaRepository;
    private final OrderClient orderClient;
    private final PaymentClient paymentClient;
    private final InventoryClient inventoryClient;
    private final int compensationMaxAttempts;
    private final long compensationBackoffMs;

    public OrderSagaOrchestrator(SagaRepository sagaRepository,
                                 OrderClient orderClient,
                                 PaymentClient paymentClient,
                                 InventoryClient inventoryClient,
                                 @Value("${saga.compensation.max-attempts}") int compensationMaxAttempts,
                                 @Value("${saga.compensation.backoff-ms}") long compensationBackoffMs) {
        this.sagaRepository = sagaRepository;
        this.orderClient = orderClient;
        this.paymentClient = paymentClient;
        this.inventoryClient = inventoryClient;
        this.compensationMaxAttempts = compensationMaxAttempts;
        this.compensationBackoffMs = compensationBackoffMs;
    }

    /** The saga definition: the ordered list of steps, each paired with its compensation. */
    private List<SagaStep> sagaDefinition() {
        return List.of(
                new SagaStep("CREATE_ORDER",
                        saga -> {
                            var order = orderClient.createOrder(new OrderClient.CreateOrderCommand(
                                    saga.getCustomerId(), saga.getProductId(), saga.getQuantity(), saga.getAmount()));
                            saga.setOrderId(order.id());
                            return "Order #" + order.id() + " created with status " + order.status();
                        },
                        "CANCEL_ORDER",
                        saga -> {
                            var order = orderClient.cancelOrder(saga.getOrderId());
                            return "Order #" + order.id() + " is now " + order.status();
                        }),

                new SagaStep("PROCESS_PAYMENT",
                        saga -> {
                            var payment = paymentClient.collectPayment(saga.getOrderId(), saga.getAmount());
                            saga.setPaymentTransactionRef(payment.transactionRef());
                            return "Collected Rs. " + saga.getAmount() + " (" + payment.transactionRef() + ")";
                        },
                        "REFUND_PAYMENT",
                        saga -> {
                            var payment = paymentClient.refundPayment(saga.getOrderId());
                            return "Refund of Rs. " + saga.getAmount() + " initiated (" + payment.refundRef()
                                    + "), payment status " + payment.status();
                        }),

                new SagaStep("RESERVE_INVENTORY",
                        saga -> {
                            var reservation = inventoryClient.reserve(saga.getOrderId(), saga.getProductId(), saga.getQuantity());
                            saga.setReservationId(reservation.id());
                            return "Reserved " + saga.getQuantity() + " x " + saga.getProductId()
                                    + " (reservation #" + reservation.id() + ")";
                        },
                        "RELEASE_INVENTORY",
                        saga -> {
                            var reservation = inventoryClient.release(saga.getOrderId());
                            return "Released " + reservation.quantity() + " x " + reservation.productId()
                                    + ", reservation " + reservation.status();
                        }),

                // Last step: nothing after it can fail, so it needs no compensation.
                new SagaStep("COMPLETE_ORDER",
                        saga -> {
                            var order = orderClient.completeOrder(saga.getOrderId());
                            return "Order #" + order.id() + " is now " + order.status();
                        },
                        null, null)
        );
    }

    public SagaInstance placeOrder(PlaceOrderRequest request) {
        SagaInstance saga = sagaRepository.save(SagaInstance.start(request));
        log.info("========== SAGA #{} STARTED: {} x {} for Rs. {} ==========",
                saga.getSagaId(), request.quantity(), request.productId(), request.amount());

        // Completed steps are pushed on a stack so compensations naturally run in reverse order.
        Deque<SagaStep> completedSteps = new ArrayDeque<>();

        for (SagaStep step : sagaDefinition()) {
            try {
                String result = step.action().apply(saga);
                saga.log(step.name(), FORWARD, SUCCESS, result);
                saga = sagaRepository.save(saga); // persist saga state after EVERY step
                completedSteps.push(step);
                log.info("[SAGA #{}] [SUCCESS] {} -> {}", saga.getSagaId(), step.name(), result);

            } catch (Exception e) {
                String reason = describe(e);
                log.error("[SAGA #{}] [FAILED]  {} -> {}", saga.getSagaId(), step.name(), reason);
                saga.log(step.name(), FORWARD, FAILED, reason);
                saga.startCompensating(step.name() + " failed: " + reason);
                saga = sagaRepository.save(saga);
                return compensate(saga, completedSteps);
            }
        }

        saga.finish(SagaStatus.COMPLETED);
        saga = sagaRepository.save(saga);
        log.info("========== SAGA #{} COMPLETED ==========", saga.getSagaId());
        return saga;
    }

    /** Runs the compensating transactions of all completed steps, newest first. */
    private SagaInstance compensate(SagaInstance saga, Deque<SagaStep> completedSteps) {
        log.warn("[SAGA #{}] Starting compensation of {} completed step(s)...", saga.getSagaId(), completedSteps.size());
        boolean allCompensated = true;

        while (!completedSteps.isEmpty()) {
            SagaStep step = completedSteps.pop();
            if (!step.hasCompensation()) {
                continue;
            }
            try {
                String result = runWithRetry(saga, step);
                saga.log(step.compensationName(), COMPENSATION, SUCCESS, result);
                log.warn("[SAGA #{}] [COMPENSATED] {} -> {}", saga.getSagaId(), step.compensationName(), result);
            } catch (Exception e) {
                // Never stop half-way: keep compensating the remaining steps, but flag the saga.
                allCompensated = false;
                String reason = describe(e);
                saga.log(step.compensationName(), COMPENSATION, FAILED,
                        reason + " -> MANUAL INTERVENTION REQUIRED");
                log.error("[SAGA #{}] [COMPENSATION FAILED] {} -> {} (manual intervention required)",
                        saga.getSagaId(), step.compensationName(), reason);
            }
            saga = sagaRepository.save(saga);
        }

        saga.finish(allCompensated ? SagaStatus.COMPENSATED : SagaStatus.COMPENSATION_FAILED);
        saga = sagaRepository.save(saga);
        log.warn("========== SAGA #{} {} ==========", saga.getSagaId(), saga.getStatus());
        return saga;
    }

    /**
     * Compensations MUST eventually succeed, so transient failures are retried.
     * This is only safe because every compensation endpoint is idempotent.
     */
    private String runWithRetry(SagaInstance saga, SagaStep step) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= compensationMaxAttempts; attempt++) {
            try {
                return step.compensation().apply(saga);
            } catch (RuntimeException e) {
                last = e;
                log.warn("[SAGA #{}] {} attempt {}/{} failed: {}",
                        saga.getSagaId(), step.compensationName(), attempt, compensationMaxAttempts, describe(e));
                if (attempt < compensationMaxAttempts) {
                    sleep(compensationBackoffMs * attempt);
                }
            }
        }
        throw last;
    }

    /** Turns a remote error into a readable message (uses the ProblemDetail "detail" field when present). */
    private static String describe(Exception e) {
        if (e instanceof RestClientResponseException http) {
            String detail;
            try {
                ProblemDetail problem = http.getResponseBodyAs(ProblemDetail.class);
                detail = (problem != null && problem.getDetail() != null) ? problem.getDetail() : http.getResponseBodyAsString();
            } catch (Exception parseFailure) {
                detail = http.getResponseBodyAsString();
            }
            return "HTTP " + http.getStatusCode().value() + " - " + detail;
        }
        if (e instanceof ResourceAccessException) {
            return "Service unreachable or timed out: " + e.getMessage();
        }
        return e.getClass().getSimpleName() + ": " + e.getMessage();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
