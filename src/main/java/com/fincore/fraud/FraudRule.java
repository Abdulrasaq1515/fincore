package com.fincore.fraud;

import com.fincore.transfer.TransferRequest;

import java.util.UUID;

public interface FraudRule {
    FraudResult evaluate(TransferRequest request, UUID debitWalletId);
}
