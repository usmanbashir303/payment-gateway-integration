package com.fintech.gateway.repository;

import com.fintech.gateway.model.Payment;
import com.fintech.gateway.model.PaymentProvider;
import com.fintech.gateway.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentReference(String paymentReference);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByProviderTransactionId(String providerTransactionId);

    List<Payment> findByProvider(PaymentProvider provider);

    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByCustomerEmail(String customerEmail);

    boolean existsByIdempotencyKey(String idempotencyKey);
}
