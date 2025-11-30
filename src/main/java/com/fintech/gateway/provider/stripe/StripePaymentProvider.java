package com.fintech.gateway.provider.stripe;

import com.fintech.gateway.dto.CreatePaymentRequest;
import com.fintech.gateway.dto.PaymentResponse;
import com.fintech.gateway.dto.RefundRequest;
import com.fintech.gateway.model.Payment;
import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.model.PaymentStatus;
import com.fintech.gateway.provider.PaymentProviderInterface;
import com.stripe.Stripe;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.net.Webhook;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Stripe payment provider implementation using Stripe Java SDK.
 * Handles payment creation, refunds, and webhook processing.
 */
@Component
@Slf4j
public class StripePaymentProvider implements PaymentProviderInterface {

    @Value("${payment.gateway.stripe.api-key}")
    private String apiKey;

    @Value("${payment.gateway.stripe.webhook-secret}")
    private String webhookSecret;

    @Value("${payment.gateway.stripe.currency:usd}")
    private String defaultCurrency;

    @PostConstruct
    public void init() {
        Stripe.apiKey = apiKey;
        log.info("Stripe Payment Provider initialized");
    }

    @Override
    public PaymentProvider getProviderType() {
        return PaymentProvider.STRIPE;
    }

    @Override
    public PaymentResponse createPayment(CreatePaymentRequest request) throws StripeException {
        log.info("Creating Stripe payment for amount: {} {}", request.getAmount(), request.getCurrency());

        // Convert amount to cents (Stripe uses smallest currency unit)
        long amountInCents = request.getAmount().multiply(BigDecimal.valueOf(100)).longValue();

        // Build payment intent parameters
        PaymentIntentCreateParams.Builder paramsBuilder = PaymentIntentCreateParams.builder()
                .setAmount(amountInCents)
                .setCurrency(request.getCurrency().toLowerCase())
                .setDescription(request.getDescription())
                .putMetadata("customer_email", request.getCustomerEmail())
                .putMetadata("idempotency_key", request.getIdempotencyKey())
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .build()
                );

        // Add customer name if provided
        if (request.getCustomerName() != null) {
            paramsBuilder.putMetadata("customer_name", request.getCustomerName());
        }

        // Add custom metadata
        if (request.getMetadata() != null) {
            request.getMetadata().forEach(paramsBuilder::putMetadata);
        }

        // Create payment intent
        PaymentIntent paymentIntent = PaymentIntent.create(paramsBuilder.build());

        log.info("Stripe payment intent created: {}", paymentIntent.getId());

        return mapToPaymentResponse(paymentIntent, request);
    }

    @Override
    public PaymentResponse getPaymentStatus(String providerTransactionId) throws StripeException {
        log.info("Retrieving Stripe payment status for: {}", providerTransactionId);

        PaymentIntent paymentIntent = PaymentIntent.retrieve(providerTransactionId);

        return PaymentResponse.builder()
                .providerTransactionId(paymentIntent.getId())
                .provider(PaymentProvider.STRIPE)
                .amount(BigDecimal.valueOf(paymentIntent.getAmount()).divide(BigDecimal.valueOf(100)))
                .currency(paymentIntent.getCurrency().toUpperCase())
                .status(mapStripeStatus(paymentIntent.getStatus()))
                .customerEmail(paymentIntent.getMetadata().get("customer_email"))
                .build();
    }

    @Override
    public PaymentResponse refundPayment(Payment payment, RefundRequest request) throws StripeException {
        log.info("Processing Stripe refund for payment: {}", payment.getPaymentReference());

        long refundAmountInCents = request.getAmount().multiply(BigDecimal.valueOf(100)).longValue();

        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(payment.getProviderTransactionId())
                .setAmount(refundAmountInCents)
                .setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER)
                .putMetadata("original_payment_ref", payment.getPaymentReference())
                .build();

        if (request.getReason() != null) {
            params = params.toBuilder().putMetadata("refund_reason", request.getReason()).build();
        }

        Refund refund = Refund.create(params);

        log.info("Stripe refund created: {}", refund.getId());

        return PaymentResponse.builder()
                .paymentReference(payment.getPaymentReference())
                .provider(PaymentProvider.STRIPE)
                .providerTransactionId(refund.getId())
                .amount(request.getAmount())
                .currency(payment.getCurrency())
                .status(PaymentStatus.REFUNDED)
                .build();
    }

    @Override
    public PaymentResponse cancelPayment(Payment payment) throws StripeException {
        log.info("Cancelling Stripe payment: {}", payment.getPaymentReference());

        PaymentIntent paymentIntent = PaymentIntent.retrieve(payment.getProviderTransactionId());
        paymentIntent = paymentIntent.cancel();

        log.info("Stripe payment cancelled: {}", paymentIntent.getId());

        return PaymentResponse.builder()
                .paymentReference(payment.getPaymentReference())
                .provider(PaymentProvider.STRIPE)
                .providerTransactionId(paymentIntent.getId())
                .status(PaymentStatus.CANCELLED)
                .build();
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        try {
            Webhook.constructEvent(payload, signature, webhookSecret);
            return true;
        } catch (SignatureVerificationException e) {
            log.error("Invalid Stripe webhook signature", e);
            return false;
        }
    }

    @Override
    public void processWebhookEvent(String payload) throws Exception {
        Event event = Event.GSON.fromJson(payload, Event.class);

        log.info("Processing Stripe webhook event: {} ({})", event.getId(), event.getType());

        switch (event.getType()) {
            case "payment_intent.succeeded":
                handlePaymentSucceeded(event);
                break;
            case "payment_intent.payment_failed":
                handlePaymentFailed(event);
                break;
            case "charge.refunded":
                handleRefund(event);
                break;
            default:
                log.info("Unhandled Stripe event type: {}", event.getType());
        }
    }

    private void handlePaymentSucceeded(Event event) {
        log.info("Payment succeeded webhook received");
        // In a real implementation, update payment status in database
    }

    private void handlePaymentFailed(Event event) {
        log.info("Payment failed webhook received");
        // In a real implementation, update payment status in database
    }

    private void handleRefund(Event event) {
        log.info("Refund webhook received");
        // In a real implementation, update payment status in database
    }

    private PaymentResponse mapToPaymentResponse(PaymentIntent paymentIntent, CreatePaymentRequest request) {
        return PaymentResponse.builder()
                .provider(PaymentProvider.STRIPE)
                .providerTransactionId(paymentIntent.getId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(mapStripeStatus(paymentIntent.getStatus()))
                .customerEmail(request.getCustomerEmail())
                .customerName(request.getCustomerName())
                .description(request.getDescription())
                .build();
    }

    private PaymentStatus mapStripeStatus(String stripeStatus) {
        return switch (stripeStatus) {
            case "requires_payment_method", "requires_confirmation", "requires_action" -> PaymentStatus.PENDING;
            case "processing" -> PaymentStatus.PROCESSING;
            case "succeeded" -> PaymentStatus.SUCCEEDED;
            case "canceled" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.FAILED;
        };
    }
}
