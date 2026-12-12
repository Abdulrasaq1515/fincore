package com.fincore.dto;

import com.fincore.model.Wallet;
import com.fincore.model.WalletStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
    UUID id,
    String accountNumber,
    BigDecimal balance,
    String currency,
    WalletStatus status,
    Instant createdAt
) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(
            wallet.getId(),
            wallet.getAccountNumber(),
            wallet.getBalance().getAmount(),
            wallet.getBalance().getCurrency(),
            wallet.getStatus(),
            wallet.getCreatedAt()
        );
    }
}
