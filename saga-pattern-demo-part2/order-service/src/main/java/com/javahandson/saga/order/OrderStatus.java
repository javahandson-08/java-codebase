package com.javahandson.saga.order;

public enum OrderStatus {
    /** Created, the rest of the flow is still running. */
    PENDING,
    /** Every step succeeded. */
    COMPLETED,
    /** Compensated - a later saga step failed. */
    CANCELLED
}
