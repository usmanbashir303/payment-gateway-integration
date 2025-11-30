package com.fintech.gateway.service;

import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.model.WebhookEvent;
import com.fintech.gateway.provider.PaymentProviderInterface;
import com.fintech.gateway.repository.WebhookEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Webhook service for handling payment provider webhook events.
 * Implements idempotent webhook processing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final WebhookEventRepository webhookEventRepository;
    private final Map<String, PaymentProviderInterface> paymentProviders;

    /**
     * Process webhook from payment provider
     */
    @Transactional
    public void processWebhook(PaymentProvider provider, String eventId, String payload, String signature) {
        log.info("Processing webhook from {}: {}", provider, eventId);

        // Check if webhook already processed (idempotency)
        if (webhookEventRepository.existsByEventId(eventId)) {
            log.info("Webhook already processed: {}", eventId);
            return;
        }

        // Get provider
        PaymentProviderInterface paymentProvider = getProvider(provider);

        // Verify webhook signature
        if (!paymentProvider.verifyWebhookSignature(payload, signature)) {
            log.error("Invalid webhook signature from {}", provider);
            saveWebhookEvent(eventId, provider, "signature_verification_failed", payload, false, "Invalid signature");
            throw new SecurityException("Invalid webhook signature");
        }

        // Save webhook event
        WebhookEvent webhookEvent = WebhookEvent.builder()
                .eventId(eventId)
                .provider(provider)
                .eventType("unknown")  // Will be updated after processing
                .payload(payload)
                .processed(false)
                .build();

        webhookEvent = webhookEventRepository.save(webhookEvent);

        try {
            // Process webhook with provider
            paymentProvider.processWebhookEvent(payload);

            // Mark as processed
            webhookEvent.setProcessed(true);
            webhookEvent.setProcessedAt(LocalDateTime.now());
            webhookEventRepository.save(webhookEvent);

            log.info("Webhook processed successfully: {}", eventId);

        } catch (Exception e) {
            log.error("Failed to process webhook {}: {}", eventId, e.getMessage(), e);
            webhookEvent.setProcessingError(e.getMessage());
            webhookEventRepository.save(webhookEvent);

            throw new RuntimeException("Webhook processing failed: " + e.getMessage(), e);
        }
    }

    private PaymentProviderInterface getProvider(PaymentProvider provider) {
        String beanName = provider.name().toLowerCase() + "PaymentProvider";
        PaymentProviderInterface paymentProvider = paymentProviders.get(beanName);

        if (paymentProvider == null) {
            throw new IllegalArgumentException("Unsupported payment provider: " + provider);
        }

        return paymentProvider;
    }

    private void saveWebhookEvent(String eventId, PaymentProvider provider, String eventType,
                                   String payload, boolean processed, String error) {
        WebhookEvent event = WebhookEvent.builder()
                .eventId(eventId)
                .provider(provider)
                .eventType(eventType)
                .payload(payload)
                .processed(processed)
                .processingError(error)
                .build();

        webhookEventRepository.save(event);
    }
}
