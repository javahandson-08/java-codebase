package com.javahandson.saga.payment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment pay(@RequestBody PaymentRequest request) {
        return paymentService.pay(request);
    }

    @PostMapping("/{orderId}/refund")
    public Payment refund(@PathVariable Long orderId) {
        return paymentService.refund(orderId);
    }

    @GetMapping("/{orderId}")
    public Payment get(@PathVariable Long orderId) {
        return paymentService.findByOrderId(orderId);
    }

    @GetMapping
    public List<Payment> all() {
        return paymentService.findAll();
    }
}
