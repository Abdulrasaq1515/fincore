package com.fincore.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
public class PspSettlementService {

    public List<PspSettlementRecord> fetchSettlements(String pspName, Instant from, Instant to) {
        log.info("Fetching settlements from {} between {} and {}", pspName, from, to);
        // TODO: call PSP settlement API
        // Paystack: GET https://api.paystack.co/settlement
        // Flutterwave: GET https://api.flutterwave.com/v3/settlements
        return List.of();
    }

    public PspSettlementRecord fetchByReference(String pspName, String pspReference) {
        log.info("Fetching settlement {} from {}", pspReference, pspName);
        // TODO: call PSP API to verify a single transaction
        return null;
    }

    public PspSettlementRecord manualRecord(String pspReference, String status,
                                             BigDecimal amount, String currency, String pspName) {
        return new PspSettlementRecord(pspReference, status, amount, currency, pspName);
    }
}
