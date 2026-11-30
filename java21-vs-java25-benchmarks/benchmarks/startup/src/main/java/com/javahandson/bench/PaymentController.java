package com.javahandson.bench;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @GetMapping
    public List<Payment> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Payment one(@PathVariable String id) {
        return service.find(id);
    }

    @PostMapping
    public Payment create(@RequestBody CreatePayment request) {
        return service.create(request.debtor(), request.creditor(), request.amount(), request.currency());
    }

    public record CreatePayment(String debtor, String creditor, BigDecimal amount, String currency) { }
}
