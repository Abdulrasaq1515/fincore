package com.fincore.payment;

import java.math.BigDecimal;

public record PspSettlementRecord(
    String pspReference,
    String status,
    BigDecimal settledAmount,
    String currency,
    String pspName
) {}
