package com.fintech.gateway.provider;

import com.fintech.gateway.dto.CreatePaymentRequest;
import com.fintech.gateway.dto.PaymentResponse;
import com.fintech.gateway.dto.RefundRequest;
import com.fintech.gateway.model.Payment;
import com.fintech.gateway.model.PaymentProvider;

/**
 * Strategy interface for payment providers.
 * Each payment gateway (Stripe, PayPal, etc.) implements this interface.
 */
public interface PaymentProviderInterface {

    /**
     * Get the payment provider type
     */
    PaymentProvider getProviderType();

    /**
     * Create a payment with the provider
     */
    PaymentResponse createPayment(CreatePaymentRequest request) throws Exception;

    /**
     * Get payment status from provider
     */
    PaymentResponse getPaymentStatus(String providerTransactionId) throws Exception;

    /**
     * Process a refund
     */
    PaymentResponse refundPayment(Payment payment, RefundRequest request) throws Exception;

    /**
     * Cancel a payment (if supported)
     */
    PaymentResponse cancelPayment(Payment payment) throws Exception;

    /**
     * Verify webhook signature for security
     */
    boolean verifyWebhookSignature(String payload, String signature);

    /**
     * Process webhook event from provider
     */
    void processWebhookEvent(String payload) throws Exception;
}
