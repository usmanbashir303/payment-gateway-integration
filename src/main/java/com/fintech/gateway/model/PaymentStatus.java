package com.fintech.gateway.model;

public enum PaymentStatus {
    PENDING,           // Payment initiated but not processed
    PROCESSING,        // Being processed by payment provider
    SUCCEEDED,         // Payment successful
    FAILED,            // Payment failed
    CANCELLED,         // Payment cancelled by user
    REFUNDED,          // Payment refunded
    PARTIALLY_REFUNDED // Part of payment refunded
}
