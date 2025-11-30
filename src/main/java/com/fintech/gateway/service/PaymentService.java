package com.fintech.gateway.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.gateway.dto.CreatePaymentRequest;
import com.fintech.gateway.dto.PaymentResponse;
import com.fintech.gateway.dto.RefundRequest;
import com.fintech.gateway.exception.PaymentNotFoundException;
import com.fintech.gateway.model.Payment;
import com.fintech.gateway.model.PaymentStatus;
import com.fintech.gateway.provider.PaymentProviderInterface;
import com.fintech.gateway.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core payment service handling payment operations with idempotency support.
 * Implements transaction consistency and provider abstraction.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final Map<String, PaymentProviderInterface> paymentProviders;
    private final ObjectMapper objectMapper;

    /**
     * Create a payment with idempotency support.
     * If idempotency key exists, return existing payment instead of creating new one.
     */
    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        log.info("Creating payment with provider: {}, amount: {} {}",
                request.getProvider(), request.getAmount(), request.getCurrency());

        // Check idempotency - prevent duplicate payments
        if (paymentRepository.existsByIdempotencyKey(request.getIdempotencyKey())) {
            log.info("Idempotency key already exists: {}", request.getIdempotencyKey());
            Payment existingPayment = paymentRepository
                    .findByIdempotencyKey(request.getIdempotencyKey())
                    .orElseThrow(() -> new IllegalStateException("Idempotency check failed"));
            return mapToResponse(existingPayment);
        }

        // Create payment record first (for consistency)
        Payment payment = Payment.builder()
                .paymentReference(generatePaymentReference())
                .idempotencyKey(request.getIdempotencyKey())
                .provider(request.getProvider())
                .amount(request.getAmount())
                .currency(request.getCurrency().toUpperCase())
                .status(PaymentStatus.PENDING)
                .customerEmail(request.getCustomerEmail())
                .customerName(request.getCustomerName())
                .description(request.getDescription())
                .metadata(serializeMetadata(request.getMetadata()))
                .retryCount(0)
                .build();

        payment = paymentRepository.save(payment);

        try {
            // Get provider and process payment
            PaymentProviderInterface provider = getProvider(request.getProvider().name());
            PaymentResponse providerResponse = provider.createPayment(request);

            // Update payment with provider details
            payment.setProviderTransactionId(providerResponse.getProviderTransactionId());
            payment.setStatus(providerResponse.getStatus());

            if (providerResponse.getStatus() == PaymentStatus.SUCCEEDED) {
                payment.setCompletedAt(LocalDateTime.now());
            }

            payment = paymentRepository.save(payment);

            log.info("Payment created successfully: {}", payment.getPaymentReference());

            return mapToResponse(payment);

        } catch (Exception e) {
            log.error("Payment creation failed: {}", e.getMessage(), e);
            payment.setStatus(PaymentStatus.FAILED);
            payment.setErrorMessage(e.getMessage());
            paymentRepository.save(payment);

            throw new RuntimeException("Payment creation failed: " + e.getMessage(), e);
        }
    }

    /**
     * Get payment by reference
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(String paymentReference) {
        log.info("Retrieving payment: {}", paymentReference);

        Payment payment = paymentRepository.findByPaymentReference(paymentReference)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentReference));

        return mapToResponse(payment);
    }

    /**
     * Get payment status from provider (real-time check)
     */
    @Transactional
    public PaymentResponse getPaymentStatusFromProvider(String paymentReference) {
        log.info("Checking payment status from provider: {}", paymentReference);

        Payment payment = paymentRepository.findByPaymentReference(paymentReference)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentReference));

        try {
            PaymentProviderInterface provider = getProvider(payment.getProvider().name());
            PaymentResponse providerResponse = provider.getPaymentStatus(payment.getProviderTransactionId());

            // Update local status if changed
            if (providerResponse.getStatus() != payment.getStatus()) {
                payment.setStatus(providerResponse.getStatus());
                if (providerResponse.getStatus() == PaymentStatus.SUCCEEDED) {
                    payment.setCompletedAt(LocalDateTime.now());
                }
                paymentRepository.save(payment);
            }

            return mapToResponse(payment);

        } catch (Exception e) {
            log.error("Failed to get payment status from provider: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve payment status: " + e.getMessage(), e);
        }
    }

    /**
     * Refund a payment
     */
    @Transactional
    public PaymentResponse refundPayment(RefundRequest request) {
        log.info("Processing refund for payment: {}", request.getPaymentReference());

        Payment payment = paymentRepository.findByPaymentReference(request.getPaymentReference())
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + request.getPaymentReference()));

        // Validate payment can be refunded
        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            throw new IllegalStateException("Can only refund succeeded payments");
        }

        if (request.getAmount().compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("Refund amount cannot exceed payment amount");
        }

        try {
            PaymentProviderInterface provider = getProvider(payment.getProvider().name());
            PaymentResponse providerResponse = provider.refundPayment(payment, request);

            // Update payment status
            if (request.getAmount().compareTo(payment.getAmount()) == 0) {
                payment.setStatus(PaymentStatus.REFUNDED);
            } else {
                payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
            }

            paymentRepository.save(payment);

            log.info("Refund processed successfully: {}", payment.getPaymentReference());

            return providerResponse;

        } catch (Exception e) {
            log.error("Refund failed: {}", e.getMessage(), e);
            throw new RuntimeException("Refund failed: " + e.getMessage(), e);
        }
    }

    /**
     * Cancel a payment
     */
    @Transactional
    public PaymentResponse cancelPayment(String paymentReference) {
        log.info("Cancelling payment: {}", paymentReference);

        Payment payment = paymentRepository.findByPaymentReference(paymentReference)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentReference));

        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            throw new IllegalStateException("Cannot cancel a succeeded payment. Use refund instead.");
        }

        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            throw new IllegalStateException("Payment already cancelled");
        }

        try {
            PaymentProviderInterface provider = getProvider(payment.getProvider().name());
            provider.cancelPayment(payment);

            payment.setStatus(PaymentStatus.CANCELLED);
            paymentRepository.save(payment);

            log.info("Payment cancelled successfully: {}", payment.getPaymentReference());

            return mapToResponse(payment);

        } catch (Exception e) {
            log.error("Payment cancellation failed: {}", e.getMessage(), e);
            throw new RuntimeException("Payment cancellation failed: " + e.getMessage(), e);
        }
    }

    /**
     * Get payments by customer email
     */
    @Transactional(readOnly = true)
    public List<PaymentResponse> getCustomerPayments(String customerEmail) {
        log.info("Retrieving payments for customer: {}", customerEmail);

        return paymentRepository.findByCustomerEmail(customerEmail).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PaymentProviderInterface getProvider(String providerName) {
        PaymentProviderInterface provider = paymentProviders.get(providerName.toLowerCase() + "PaymentProvider");
        if (provider == null) {
            throw new IllegalArgumentException("Unsupported payment provider: " + providerName);
        }
        return provider;
    }

    private String generatePaymentReference() {
        return "PAY-" + UUID.randomUUID().toString().toUpperCase().substring(0, 13);
    }

    private String serializeMetadata(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize metadata", e);
            return null;
        }
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .paymentReference(payment.getPaymentReference())
                .provider(payment.getProvider())
                .providerTransactionId(payment.getProviderTransactionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .customerEmail(payment.getCustomerEmail())
                .customerName(payment.getCustomerName())
                .description(payment.getDescription())
                .errorMessage(payment.getErrorMessage())
                .createdAt(payment.getCreatedAt())
                .completedAt(payment.getCompletedAt())
                .build();
    }
}
