package com.fincore.dto;

import com.fincore.model.PaymentStatus;
import com.fincore.model.PaymentTransaction;
import com.fincore.model.PaymentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
    UUID id,
    PaymentType type,
    BigDecimal amount,
    String currency,
    PaymentStatus status,
    Instant createdAt
) {
    public static PaymentResponse from(PaymentTransaction ptx) {
        return new PaymentResponse(
            ptx.getId(),
            ptx.getType(),
            ptx.getAmount(),
            ptx.getCurrency(),
            ptx.getStatus(),
            ptx.getCreatedAt()
        );
    }
}
