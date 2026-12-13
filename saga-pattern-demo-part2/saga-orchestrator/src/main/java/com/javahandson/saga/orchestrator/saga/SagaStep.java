package com.javahandson.saga.orchestrator.saga;

import java.util.function.Function;

/**
 * A saga step = a forward action + the compensating action that semantically undoes it.
 * Each function returns a human-readable message for the saga log.
 *
 * @param name             forward step name, e.g. PROCESS_PAYMENT
 * @param action           calls the participant service (local transaction there)
 * @param compensationName e.g. REFUND_PAYMENT, or null when the step needs no compensation
 * @param compensation     calls the participant to reverse the business effect, or null
 */
public record SagaStep(String name,
                       Function<SagaInstance, String> action,
                       String compensationName,
                       Function<SagaInstance, String> compensation) {

    public boolean hasCompensation() {
        return compensation != null;
    }
}
