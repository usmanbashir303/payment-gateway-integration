package com.fintech.gateway.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments", indexes = {
    @Index(name = "idx_payment_reference", columnList = "paymentReference"),
    @Index(name = "idx_idempotency_key", columnList = "idempotencyKey"),
    @Index(name = "idx_provider_transaction_id", columnList = "providerTransactionId"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_provider", columnList = "provider")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String paymentReference;

    @Column(unique = true, nullable = false, length = 100)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentProvider provider;

    @Column(length = 100)
    private String providerTransactionId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(length = 100)
    private String customerEmail;

    @Column(length = 100)
    private String customerName;

    @Column(length = 500)
    private String description;

    @Column(length = 1000)
    private String metadata;  // JSON string for additional data

    @Column(length = 1000)
    private String errorMessage;

    @Column(nullable = false)
    private Integer retryCount = 0;

    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;  // Optimistic locking
}
