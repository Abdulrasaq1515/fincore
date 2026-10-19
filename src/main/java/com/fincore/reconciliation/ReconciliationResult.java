package com.fincore.reconciliation;

import com.fincore.payment.PaymentTransaction;

import java.math.BigDecimal;
import java.util.List;

/**
 * Result of reconciling one payment transaction against its PSP settlement record.
 */
public record ReconciliationResult(
    PaymentTransaction ourTx,
    String pspName,
    String pspReference,
    MismatchType mismatch,
    String detail
) {
    public enum MismatchType {
        MATCHED,                    // Amount and status agree with PSP
        AMOUNT_MISMATCH,           // We recorded a different amount than PSP settled
        STATUS_MISMATCH,           // We say COMPLETED but PSP says failed/pending
        MISSING_FROM_PSP_REPORT,   // We have a record but PSP has no settlement for it
        MISSING_FROM_OUR_RECORDS,  // PSP settled a transaction we don't have on file
        STALE_PENDING               // PENDING for >1 hour with no PSP confirmation
    }

    public boolean isMismatch() {
        return mismatch != MismatchType.MATCHED;
    }

    public static List<ReconciliationResult> matchedOnly() {
        return List.of();
    }
}
