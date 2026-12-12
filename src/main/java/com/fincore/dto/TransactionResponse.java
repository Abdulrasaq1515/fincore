package com.fincore.dto;

import com.fincore.model.Transaction;
import com.fincore.model.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
    UUID id,
    BigDecimal amount,
    String currency,
    TransactionStatus status,
    String reference,
    Instant createdAt
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
            tx.getId(),
            tx.getMoney().getAmount(),
            tx.getMoney().getCurrency(),
            tx.getStatus(),
            tx.getReference(),
            tx.getCreatedAt()
        );
    }
}
