package com.fincore.fraud;

import com.fincore.dto.TransferRequest;

import java.util.UUID;

public interface FraudRule {
    FraudResult evaluate(TransferRequest request, UUID debitWalletId);
}
