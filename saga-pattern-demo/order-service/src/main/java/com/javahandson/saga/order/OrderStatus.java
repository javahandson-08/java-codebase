package com.javahandson.saga.order;

public enum OrderStatus {
    /** Created, saga still running. */
    PENDING,
    /** All saga steps succeeded. */
    COMPLETED,
    /** Compensated - a later saga step failed. */
    CANCELLED
}
