package com.fincore.payment;

import java.math.BigDecimal;

/**
 * A single line from a PSP's settlement report.
 * The PSP is the source of truth — if our records don't match this, we have a mismatch.
 */
public record PspSettlementRecord(
    String pspReference,
    String status,       // "success" | "failed" | "pending" — as reported by PSP
    BigDecimal settledAmount,
    String currency,
    String pspName
) {}
