package com.fincore.fraud.rules;

import com.fincore.fraud.FraudResult;
import com.fincore.fraud.FraudRule;
import com.fincore.transfer.TransferRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class AmountLimitRule implements FraudRule {

    private static final BigDecimal MAX_SINGLE_TRANSFER = new BigDecimal("5000000");

    @Override
    public FraudResult evaluate(TransferRequest request, UUID debitWalletId) {
        if (request.amount().compareTo(MAX_SINGLE_TRANSFER) > 0)
            return FraudResult.block("Transfer exceeds single transaction limit");
        return FraudResult.pass();
    }
}
