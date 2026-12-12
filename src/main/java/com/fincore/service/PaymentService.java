package com.fincore.service;

import com.fincore.common.Money;
import com.fincore.dto.DepositRequest;
import com.fincore.dto.PayoutRequest;
import com.fincore.model.PaymentTransaction;
import com.fincore.model.PaymentType;
import com.fincore.model.Wallet;
import com.fincore.payment.PspClient;
import com.fincore.payment.PspResponse;
import com.fincore.repository.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final List<PspClient> pspClients;
    private final PaymentTransactionRepository paymentTxRepository;
    private final WalletService walletService;
    private final AuditService auditService;

    @Transactional
    public PaymentTransaction deposit(String userId, DepositRequest req) {
        return paymentTxRepository.findByIdempotencyKey(req.idempotencyKey())
            .orElseGet(() -> executeDeposit(userId, req));
    }

    @Transactional
    public PaymentTransaction payout(String userId, PayoutRequest req) {
        return paymentTxRepository.findByIdempotencyKey(req.idempotencyKey())
            .orElseGet(() -> executePayout(userId, req));
    }

    public List<PaymentTransaction> history(UUID walletId) {
        return paymentTxRepository.findByWalletIdOrderByCreatedAtDesc(walletId);
    }

    private PaymentTransaction executeDeposit(String userId, DepositRequest req) {
        Wallet wallet = walletService.getByUserId(userId);
        PaymentTransaction ptx = paymentTxRepository.save(
            new PaymentTransaction(req.idempotencyKey(), wallet.getId(), PaymentType.DEPOSIT,
                req.amount(), req.currency())
        );
        try {
            PspResponse response = executeWithFailover(
                client -> client.deposit(ptx.getId().toString(), req.amount(), req.currency())
            );
            wallet.credit(new Money(req.amount(), req.currency()));
            ptx.complete(response.providerReference().split("_")[0], response.providerReference());
            auditService.log(userId, "DEPOSIT", "PaymentTransaction", ptx.getId().toString(),
                "amount=" + req.amount() + " " + req.currency());
        } catch (Exception e) {
            ptx.fail();
            throw e;
        }
        return paymentTxRepository.save(ptx);
    }

    private PaymentTransaction executePayout(String userId, PayoutRequest req) {
        Wallet wallet = walletService.getByIdWithLock(walletService.getByUserId(userId).getId());
        if (!wallet.isActive()) throw new IllegalStateException("Wallet is not active");

        PaymentTransaction ptx = new PaymentTransaction(req.idempotencyKey(), wallet.getId(),
            PaymentType.PAYOUT, req.amount(), req.currency());
        ptx.setPayoutDetails(req.accountNumber(), req.bankCode());
        paymentTxRepository.save(ptx);

        try {
            wallet.debit(new Money(req.amount(), req.currency()));
            PspResponse response = executeWithFailover(
                client -> client.payout(ptx.getId().toString(), req.amount(), req.currency(),
                    req.accountNumber(), req.bankCode())
            );
            ptx.complete(response.providerReference().split("_")[0], response.providerReference());
            auditService.log(userId, "PAYOUT", "PaymentTransaction", ptx.getId().toString(),
                "amount=" + req.amount() + " to=" + req.accountNumber());
        } catch (Exception e) {
            ptx.fail();
            throw e;
        }
        return paymentTxRepository.save(ptx);
    }

    private PspResponse executeWithFailover(Function<PspClient, PspResponse> operation) {
        for (PspClient client : pspClients) {
            PspResponse response = operation.apply(client);
            if (response.success()) return response;
            log.warn("PSP {} failed, trying next", client.getName());
        }
        throw new IllegalStateException("All PSP providers failed");
    }
}
