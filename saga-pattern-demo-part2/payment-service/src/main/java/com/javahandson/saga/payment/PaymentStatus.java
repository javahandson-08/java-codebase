package com.javahandson.saga.payment;

public enum PaymentStatus {
    /** Money collected from the customer. */
    COMPLETED,

    /** Compensated - money returned because a later saga step failed. */
    REFUNDED
}
