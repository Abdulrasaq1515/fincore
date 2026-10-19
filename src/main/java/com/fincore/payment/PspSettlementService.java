package com.fincore.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Fetches settlement reports from each PSP.
 * In production: call Paystack's /settlement endpoint and Flutterwave's settlement API,
 * or parse a nightly CSV dropped into an SFTP/S3 bucket.
 *
 * Each PSP's report is the source of truth for what actually happened on their side.
 */
@Slf4j
@Service
public class PspSettlementService {

    /**
     * Fetch all settlement records from a given PSP for a time window.
     * Stub returns empty — real impl hits PSP API.
     */
    public List<PspSettlementRecord> fetchSettlements(String pspName, Instant from, Instant to) {
        log.info("Fetching settlements from {} between {} and {}", pspName, from, to);
        // TODO: call PSP settlement API
        // Paystack: GET https://api.paystack.co/settlement
        // Flutterwave: GET https://api.flutterwave.com/v3/settlements
        return List.of();
    }

    /**
     * Fetch a single settlement record by PSP reference (for ad-hoc verification).
     */
    public PspSettlementRecord fetchByReference(String pspName, String pspReference) {
        log.info("Fetching settlement {} from {}", pspReference, pspName);
        // TODO: call PSP API to verify a single transaction
        return null;
    }

    /**
     * Build a settlement record manually (for testing or manual reconciliation).
     */
    public PspSettlementRecord manualRecord(String pspReference, String status,
                                              BigDecimal amount, String currency, String pspName) {
        return new PspSettlementRecord(pspReference, status, amount, currency, pspName);
    }
}
