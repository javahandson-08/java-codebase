package com.javahandson.saga.inventory;

public enum ReservationStatus {
    /** Stock is held for the order. */
    RESERVED,

    /** Compensated - stock returned to the shelf. */
    RELEASED
}
