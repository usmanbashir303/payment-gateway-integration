package com.fintech.gateway.controller;

import com.fintech.gateway.dto.CreatePaymentRequest;
import com.fintech.gateway.dto.PaymentResponse;
import com.fintech.gateway.dto.RefundRequest;
import com.fintech.gateway.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API controller for payment operations.
 * All endpoints require API key authentication (see Security Config).
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Create a new payment
     */
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody CreatePaymentRequest request) {
        PaymentResponse response = paymentService.createPayment(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Get payment by reference
     */
    @GetMapping("/{paymentReference}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable String paymentReference) {
        PaymentResponse response = paymentService.getPayment(paymentReference);
        return ResponseEntity.ok(response);
    }

    /**
     * Get real-time payment status from provider
     */
    @GetMapping("/{paymentReference}/status")
    public ResponseEntity<PaymentResponse> getPaymentStatus(@PathVariable String paymentReference) {
        PaymentResponse response = paymentService.getPaymentStatusFromProvider(paymentReference);
        return ResponseEntity.ok(response);
    }

    /**
     * Refund a payment
     */
    @PostMapping("/refund")
    public ResponseEntity<PaymentResponse> refundPayment(@Valid @RequestBody RefundRequest request) {
        PaymentResponse response = paymentService.refundPayment(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Cancel a payment
     */
    @PostMapping("/{paymentReference}/cancel")
    public ResponseEntity<PaymentResponse> cancelPayment(@PathVariable String paymentReference) {
        PaymentResponse response = paymentService.cancelPayment(paymentReference);
        return ResponseEntity.ok(response);
    }

    /**
     * Get all payments for a customer
     */
    @GetMapping("/customer/{customerEmail}")
    public ResponseEntity<List<PaymentResponse>> getCustomerPayments(@PathVariable String customerEmail) {
        List<PaymentResponse> payments = paymentService.getCustomerPayments(customerEmail);
        return ResponseEntity.ok(payments);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "Payment Gateway Integration"
        ));
    }
}
