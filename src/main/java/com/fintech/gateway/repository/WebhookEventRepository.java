package com.fintech.gateway.repository;

import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.model.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

    Optional<WebhookEvent> findByEventId(String eventId);

    List<WebhookEvent> findByProvider(PaymentProvider provider);

    List<WebhookEvent> findByProcessed(Boolean processed);

    List<WebhookEvent> findByProviderAndProcessed(PaymentProvider provider, Boolean processed);

    boolean existsByEventId(String eventId);
}
