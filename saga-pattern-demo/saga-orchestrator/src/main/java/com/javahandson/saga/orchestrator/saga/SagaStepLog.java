package com.javahandson.saga.orchestrator.saga;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

/** One line of the saga's audit trail, e.g. "PROCESS_PAYMENT | FORWARD | SUCCESS | Collected Rs. 20000". */
@Embeddable
public class SagaStepLog {

    public enum Phase { FORWARD, COMPENSATION }

    public enum Outcome { SUCCESS, FAILED }

    private String step;

    @Enumerated(EnumType.STRING)
    private Phase phase;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    @Column(length = 1000)
    private String message;

    private Instant at;

    protected SagaStepLog() {
        // for JPA
    }

    public SagaStepLog(String step, Phase phase, Outcome outcome, String message) {
        this.step = step;
        this.phase = phase;
        this.outcome = outcome;
        this.message = message;
        this.at = Instant.now();
    }

    public String getStep() { return step; }
    public Phase getPhase() { return phase; }
    public Outcome getOutcome() { return outcome; }
    public String getMessage() { return message; }
    public Instant getAt() { return at; }
}
