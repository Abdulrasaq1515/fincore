package com.fincore.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {
    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);
    List<PaymentTransaction> findByWalletIdOrderByCreatedAtDesc(UUID walletId);
    List<PaymentTransaction> findByStatusAndCreatedAtBefore(PaymentStatus status, Instant before);
    List<PaymentTransaction> findByPspNameAndCreatedAtBetween(String pspName, Instant from, Instant to);
}
