package com.fintech.gateway.controller;

import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Webhook controller for receiving payment provider callbacks.
 * Note: Webhook endpoints do NOT require API key (providers can't send custom headers).
 * Security is handled via webhook signature verification.
 */
@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final WebhookService webhookService;

    /**
     * Stripe webhook endpoint
     */
    @PostMapping("/stripe")
    public ResponseEntity<Map<String, String>> stripeWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {

        log.info("Received Stripe webhook");

        try {
            // Extract event ID from payload (in real implementation, parse JSON)
            String eventId = extractEventId(payload, "stripe");

            webhookService.processWebhook(PaymentProvider.STRIPE, eventId, payload, signature);

            return ResponseEntity.ok(Map.of("status", "received"));

        } catch (SecurityException e) {
            log.error("Stripe webhook signature verification failed", e);
            return ResponseEntity.status(403).body(Map.of("error", "Invalid signature"));

        } catch (Exception e) {
            log.error("Stripe webhook processing failed", e);
            return ResponseEntity.status(500).body(Map.of("error", "Processing failed"));
        }
    }

    /**
     * PayPal webhook endpoint
     */
    @PostMapping("/paypal")
    public ResponseEntity<Map<String, String>> paypalWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "Paypal-Transmission-Sig", required = false) String signature) {

        log.info("Received PayPal webhook");

        try {
            String eventId = extractEventId(payload, "paypal");

            webhookService.processWebhook(PaymentProvider.PAYPAL, eventId, payload, signature);

            return ResponseEntity.ok(Map.of("status", "received"));

        } catch (SecurityException e) {
            log.error("PayPal webhook signature verification failed", e);
            return ResponseEntity.status(403).body(Map.of("error", "Invalid signature"));

        } catch (Exception e) {
            log.error("PayPal webhook processing failed", e);
            return ResponseEntity.status(500).body(Map.of("error", "Processing failed"));
        }
    }

    /**
     * Extract event ID from webhook payload
     * In production, parse JSON properly
     */
    private String extractEventId(String payload, String provider) {
        // Simplified event ID extraction for demo
        // In production, parse JSON and extract actual event ID
        return provider.toUpperCase() + "-EVENT-" + System.currentTimeMillis();
    }
}
