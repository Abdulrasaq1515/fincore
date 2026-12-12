package com.fincore.reconciliation;

import com.fincore.model.PaymentTransaction;

public record ReconciliationResult(
    PaymentTransaction ourTx,
    String pspName,
    String pspReference,
    MismatchType mismatch,
    String detail
) {
    public enum MismatchType {
        MATCHED,
        AMOUNT_MISMATCH,
        STATUS_MISMATCH,
        MISSING_FROM_PSP_REPORT,
        MISSING_FROM_OUR_RECORDS,
        STALE_PENDING
    }

    public boolean isMismatch() {
        return mismatch != MismatchType.MATCHED;
    }
}
