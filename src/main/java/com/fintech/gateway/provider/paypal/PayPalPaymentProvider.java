package com.fintech.gateway.provider.paypal;

import com.fintech.gateway.dto.CreatePaymentRequest;
import com.fintech.gateway.dto.PaymentResponse;
import com.fintech.gateway.dto.RefundRequest;
import com.fintech.gateway.model.Payment;
import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.model.PaymentStatus;
import com.fintech.gateway.provider.PaymentProviderInterface;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mock PayPal payment provider for demonstration purposes.
 * In production, integrate with actual PayPal REST API or SDK.
 */
@Component
@Slf4j
public class PayPalPaymentProvider implements PaymentProviderInterface {

    @Value("${payment.gateway.paypal.client-id}")
    private String clientId;

    @Value("${payment.gateway.paypal.client-secret}")
    private String clientSecret;

    @Value("${payment.gateway.paypal.mode:sandbox}")
    private String mode;

    @Override
    public PaymentProvider getProviderType() {
        return PaymentProvider.PAYPAL;
    }

    @Override
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        log.info("Creating PayPal payment (MOCK) for amount: {} {}", request.getAmount(), request.getCurrency());

        // Simulate PayPal payment creation
        String paypalOrderId = "PAYPAL-" + UUID.randomUUID().toString().toUpperCase();

        log.info("Mock PayPal payment created: {}", paypalOrderId);

        return PaymentResponse.builder()
                .provider(PaymentProvider.PAYPAL)
                .providerTransactionId(paypalOrderId)
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(PaymentStatus.PENDING)  // PayPal requires user approval
                .customerEmail(request.getCustomerEmail())
                .customerName(request.getCustomerName())
                .description(request.getDescription())
                .build();
    }

    @Override
    public PaymentResponse getPaymentStatus(String providerTransactionId) {
        log.info("Retrieving PayPal payment status (MOCK) for: {}", providerTransactionId);

        // Simulate successful payment (in real implementation, call PayPal API)
        return PaymentResponse.builder()
                .providerTransactionId(providerTransactionId)
                .provider(PaymentProvider.PAYPAL)
                .status(PaymentStatus.SUCCEEDED)
                .build();
    }

    @Override
    public PaymentResponse refundPayment(Payment payment, RefundRequest request) {
        log.info("Processing PayPal refund (MOCK) for payment: {}", payment.getPaymentReference());

        String refundId = "REFUND-" + UUID.randomUUID().toString().toUpperCase();

        log.info("Mock PayPal refund created: {}", refundId);

        return PaymentResponse.builder()
                .paymentReference(payment.getPaymentReference())
                .provider(PaymentProvider.PAYPAL)
                .providerTransactionId(refundId)
                .amount(request.getAmount())
                .currency(payment.getCurrency())
                .status(PaymentStatus.REFUNDED)
                .build();
    }

    @Override
    public PaymentResponse cancelPayment(Payment payment) {
        log.info("Cancelling PayPal payment (MOCK): {}", payment.getPaymentReference());

        return PaymentResponse.builder()
                .paymentReference(payment.getPaymentReference())
                .provider(PaymentProvider.PAYPAL)
                .providerTransactionId(payment.getProviderTransactionId())
                .status(PaymentStatus.CANCELLED)
                .build();
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        log.info("Verifying PayPal webhook signature (MOCK)");
        // In real implementation, verify PayPal webhook signature
        // For mock, always return true
        return true;
    }

    @Override
    public void processWebhookEvent(String payload) {
        log.info("Processing PayPal webhook event (MOCK)");
        // In real implementation, parse and process PayPal webhook events
        // PayPal sends events like: PAYMENT.CAPTURE.COMPLETED, PAYMENT.CAPTURE.REFUNDED
    }
}
