package com.javahandson.saga.orchestrator.saga;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/saga")
public class SagaController {

    private final OrderSagaOrchestrator orchestrator;
    private final SagaRepository sagaRepository;

    public SagaController(OrderSagaOrchestrator orchestrator, SagaRepository sagaRepository) {
        this.orchestrator = orchestrator;
        this.sagaRepository = sagaRepository;
    }

    /**
     * Entry point: place an order through the saga.
     * 201 CREATED when the saga completed, 409 CONFLICT when it was rolled back via compensations.
     * Either way, the body contains the full saga state + step log.
     */
    @PostMapping("/orders")
    public ResponseEntity<SagaInstance> placeOrder(@RequestBody PlaceOrderRequest request) {
        SagaInstance saga = orchestrator.placeOrder(request);
        HttpStatus status = saga.getStatus() == SagaStatus.COMPLETED ? HttpStatus.CREATED : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(saga);
    }

    @GetMapping("/{sagaId}")
    public SagaInstance get(@PathVariable Long sagaId) {
        return sagaRepository.findById(sagaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saga #" + sagaId + " not found"));
    }

    @GetMapping
    public List<SagaInstance> all() {
        return sagaRepository.findAll(Sort.by(Sort.Direction.DESC, "sagaId"));
    }
}
