package com.javahandson.saga.orchestrator.saga;

public enum SagaStatus {
    /** Forward steps are executing. */
    STARTED,
    /** Every forward step succeeded - happy path. */
    COMPLETED,
    /** A step failed; compensations are running in reverse order. */
    COMPENSATING,
    /** A step failed and every completed step was successfully compensated. */
    COMPENSATED,
    /** A compensation itself failed even after retries - needs MANUAL intervention. */
    COMPENSATION_FAILED
}
