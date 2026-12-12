package com.fincore.dto;

import com.fincore.model.EntryType;
import com.fincore.model.LedgerEntry;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
    UUID id,
    UUID transactionId,
    EntryType type,
    BigDecimal amount,
    String currency,
    Instant createdAt
) {
    public static LedgerEntryResponse from(LedgerEntry entry) {
        return new LedgerEntryResponse(
            entry.getId(),
            entry.getTransactionId(),
            entry.getType(),
            entry.getMoney().getAmount(),
            entry.getMoney().getCurrency(),
            entry.getCreatedAt()
        );
    }
}
