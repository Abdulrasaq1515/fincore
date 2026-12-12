package com.fincore.reconciliation;

import com.fincore.model.PaymentStatus;
import com.fincore.model.PaymentTransaction;
import com.fincore.payment.PspSettlementRecord;
import com.fincore.payment.PspSettlementService;
import com.fincore.repository.PaymentTransactionRepository;
import com.fincore.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReconciliationJob {

    private final PaymentTransactionRepository paymentTxRepository;
    private final PspSettlementService pspSettlementService;
    private final AuditService auditService;

    private static final List<String> PSP_NAMES = List.of("paystack", "flutterwave");

    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void reconcile() {
        log.info("=== Nightly reconciliation starting ===");

        Instant yesterday = LocalDate.now(ZoneOffset.UTC)
            .minusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant today = LocalDate.now(ZoneOffset.UTC)
            .atStartOfDay().toInstant(ZoneOffset.UTC);

        List<ReconciliationResult> results = new ArrayList<>();

        for (String pspName : PSP_NAMES) {
            results.addAll(reconcilePsp(pspName, yesterday, today));
        }

        results.addAll(flagStalePending());

        long mismatches = results.stream().filter(ReconciliationResult::isMismatch).count();
        log.info("=== Reconciliation complete: {} total, {} mismatches ===",
            results.size(), mismatches);

        if (mismatches > 0) {
            log.warn("ACTION REQUIRED: {} reconciliation mismatches detected", mismatches);
        }
    }

    private List<ReconciliationResult> reconcilePsp(String pspName, Instant from, Instant to) {
        List<PspSettlementRecord> settlements = pspSettlementService.fetchSettlements(pspName, from, to);

        if (settlements.isEmpty()) {
            log.info("No settlement records returned from {} (API not yet integrated or no activity)", pspName);
            return List.of();
        }

        List<PaymentTransaction> ourTxs = paymentTxRepository
            .findByPspNameAndCreatedAtBetween(pspName, from, to);
        Map<String, PaymentTransaction> ourByPspRef = ourTxs.stream()
            .filter(t -> t.getPspReference() != null)
            .collect(Collectors.toMap(PaymentTransaction::getPspReference, t -> t));

        List<ReconciliationResult> results = new ArrayList<>();

        for (PspSettlementRecord settlement : settlements) {
            PaymentTransaction ourTx = ourByPspRef.get(settlement.pspReference());

            if (ourTx == null) {
                ReconciliationResult r = new ReconciliationResult(
                    null, pspName, settlement.pspReference(),
                    ReconciliationResult.MismatchType.MISSING_FROM_OUR_RECORDS,
                    "PSP settled " + settlement.settledAmount() + " but no local record found"
                );
                log.error("RECON MISMATCH [{}]: {}", r.mismatch(), r.detail());
                auditService.log("SYSTEM", "RECONCILIATION_MISMATCH", "PaymentTransaction",
                    settlement.pspReference(), r.detail());
                results.add(r);
                continue;
            }

            ourByPspRef.remove(settlement.pspReference());

            ReconciliationResult r = compareRecord(ourTx, settlement);
            if (r.isMismatch()) {
                log.error("RECON MISMATCH [{}] txId={}: {}", r.mismatch(), ourTx.getId(), r.detail());
                auditService.log("SYSTEM", "RECONCILIATION_MISMATCH", "PaymentTransaction",
                    ourTx.getId().toString(), r.detail());
            }
            results.add(r);
        }

        for (PaymentTransaction missing : ourByPspRef.values()) {
            if (missing.getStatus() == PaymentStatus.COMPLETED) {
                ReconciliationResult r = new ReconciliationResult(
                    missing, pspName, missing.getPspReference(),
                    ReconciliationResult.MismatchType.MISSING_FROM_PSP_REPORT,
                    "We show COMPLETED but " + pspName + " has no settlement for ref=" + missing.getPspReference()
                );
                log.error("RECON MISMATCH [{}] txId={}: {}", r.mismatch(), missing.getId(), r.detail());
                auditService.log("SYSTEM", "RECONCILIATION_MISMATCH", "PaymentTransaction",
                    missing.getId().toString(), r.detail());
                results.add(r);
            }
        }

        return results;
    }

    private ReconciliationResult compareRecord(PaymentTransaction ourTx, PspSettlementRecord settlement) {
        if (ourTx.getAmount().compareTo(settlement.settledAmount()) != 0) {
            String detail = String.format("Amount mismatch: we have %s, PSP settled %s",
                ourTx.getAmount(), settlement.settledAmount());
            return new ReconciliationResult(ourTx, settlement.pspName(), settlement.pspReference(),
                ReconciliationResult.MismatchType.AMOUNT_MISMATCH, detail);
        }

        boolean pspSuccess = "success".equalsIgnoreCase(settlement.status());
        if (ourTx.getStatus() == PaymentStatus.COMPLETED && !pspSuccess) {
            String detail = "We show COMPLETED but PSP reports status=" + settlement.status();
            return new ReconciliationResult(ourTx, settlement.pspName(), settlement.pspReference(),
                ReconciliationResult.MismatchType.STATUS_MISMATCH, detail);
        }

        return new ReconciliationResult(ourTx, settlement.pspName(), settlement.pspReference(),
            ReconciliationResult.MismatchType.MATCHED, "OK");
    }

    private List<ReconciliationResult> flagStalePending() {
        Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        List<PaymentTransaction> stale = paymentTxRepository
            .findByStatusAndCreatedAtBefore(PaymentStatus.PENDING, oneHourAgo);

        if (stale.isEmpty()) return List.of();

        log.warn("Found {} stale PENDING transactions older than 1 hour", stale.size());
        List<ReconciliationResult> results = new ArrayList<>();

        for (PaymentTransaction ptx : stale) {
            String detail = "PENDING for >" + ChronoUnit.HOURS.between(ptx.getCreatedAt(), Instant.now()) +
                "h — check with PSP manually. ref=" + ptx.getPspReference();
            log.warn("STALE PENDING: id={} type={} amount={} psp={}", ptx.getId(), ptx.getType(),
                ptx.getAmount(), ptx.getPspName());
            auditService.log("SYSTEM", "RECONCILIATION_STALE_PENDING", "PaymentTransaction",
                ptx.getId().toString(), detail);
            results.add(new ReconciliationResult(ptx, ptx.getPspName(), ptx.getPspReference(),
                ReconciliationResult.MismatchType.STALE_PENDING, detail));
        }
        return results;
    }
}
