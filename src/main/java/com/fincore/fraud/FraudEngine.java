package com.fincore.fraud;

import com.fincore.transfer.TransferRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FraudEngine {

    private final List<FraudRule> rules;

    public void evaluate(TransferRequest request, UUID debitWalletId) {
        for (FraudRule rule : rules) {
            FraudResult result = rule.evaluate(request, debitWalletId);
            if (result.blocked())
                throw new IllegalStateException("Transaction blocked: " + result.reason());
        }
    }
}
