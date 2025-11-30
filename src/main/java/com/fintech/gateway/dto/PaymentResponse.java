package com.fintech.gateway.dto;

import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.model.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private String paymentReference;
    private PaymentProvider provider;
    private String providerTransactionId;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String customerEmail;
    private String customerName;
    private String description;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
