package com.fincore.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PayoutRequest(
    @NotBlank String idempotencyKey,
    @NotNull @Positive BigDecimal amount,
    @NotBlank @Size(min = 3, max = 3) String currency,
    @NotBlank @Pattern(regexp = "^[0-9]{10}$") String accountNumber,
    @NotBlank @Size(min = 3, max = 10) String bankCode
) {}
