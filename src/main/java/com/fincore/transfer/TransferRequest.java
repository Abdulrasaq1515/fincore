package com.fincore.transfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransferRequest(
    @NotBlank String idempotencyKey,
    @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "Must be a 10-digit account number") String creditAccountNumber,
    @NotNull @Positive BigDecimal amount,
    @NotBlank @Size(min = 3, max = 3) String currency,
    @Size(max = 255) @Pattern(regexp = "^[a-zA-Z0-9 _\\-./]*$") String reference
) {}
