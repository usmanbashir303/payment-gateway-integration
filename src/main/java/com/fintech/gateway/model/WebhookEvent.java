package com.fintech.gateway.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "webhook_events", indexes = {
    @Index(name = "idx_event_id", columnList = "eventId"),
    @Index(name = "idx_provider", columnList = "provider"),
    @Index(name = "idx_processed", columnList = "processed")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 100)
    private String eventId;  // Event ID from provider

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentProvider provider;

    @Column(nullable = false, length = 50)
    private String eventType;  // e.g., payment_intent.succeeded

    @Column(columnDefinition = "TEXT")
    private String payload;  // Full webhook payload (JSON)

    @Column(nullable = false)
    private Boolean processed = false;

    @Column(length = 1000)
    private String processingError;

    private LocalDateTime processedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime receivedAt;
}
