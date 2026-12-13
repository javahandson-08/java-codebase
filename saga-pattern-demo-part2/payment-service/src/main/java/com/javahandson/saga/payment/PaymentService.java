package com.javahandson.saga.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository repository;
    private final BigDecimal maxAmount;

    public PaymentService(PaymentRepository repository, @Value("${payment.max-amount}") BigDecimal maxAmount) {
        this.repository = repository;
        this.maxAmount = maxAmount;
    }

    /** Collects the money in a LOCAL transaction of the payment DB. */
    @Transactional
    public Payment pay(PaymentRequest request) {

        Optional<Payment> existing = repository.findByOrderId(request.orderId());
        if (existing.isPresent()) {
            log.info("[PAYMENT] Payment for order #{} already exists (idempotent) -> {}", request.orderId(), existing.get().getTransactionRef());
            return existing.get();
        }

        if (request.amount().compareTo(maxAmount) > 0) {
            log.error("[PAYMENT] DECLINED for order #{}: Rs. {} exceeds limit Rs. {}", request.orderId(), request.amount(), maxAmount);
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Payment declined: Rs. " + request.amount() + " exceeds limit of Rs. " + maxAmount);
        }
        Payment payment = repository.save(new Payment(request.orderId(), request.amount()));
        log.info("[PAYMENT] Collected Rs. {} for order #{} -> {}", payment.getAmount(), payment.getOrderId(), payment.getTransactionRef());
        return payment;
    }

    @Transactional
    public Payment refund(Long orderId) {
        Payment payment = repository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No payment found for order #" + orderId));
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            log.info("[PAYMENT] Order #{} already REFUNDED (idempotent no-op)", orderId);
            return payment;
        }
        payment.refund();
        log.warn("[PAYMENT] COMPENSATION: Refunded Rs. {} for order #{} -> {}", payment.getAmount(), orderId, payment.getRefundRef());
        return payment;
    }

    @Transactional(readOnly = true)
    public Payment findByOrderId(Long orderId) {
        return repository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No payment found for order #" + orderId));
    }
}
