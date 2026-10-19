package com.fincore.transfer;

import com.fincore.common.Money;
import com.fincore.compliance.AuditService;
import com.fincore.compliance.KycService;
import com.fincore.fraud.FraudEngine;
import com.fincore.fraud.FraudEventPublisher;
import com.fincore.ledger.LedgerService;
import com.fincore.wallet.Wallet;
import com.fincore.wallet.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransactionRepository transactionRepository;
    private final WalletService walletService;
    private final LedgerService ledgerService;
    private final FraudEngine fraudEngine;
    private final FraudEventPublisher fraudEventPublisher;
    private final AuditService auditService;
    private final KycService kycService;

    public void assertWalletOwnership(String userId, UUID walletId) {
        Wallet wallet = walletService.getByUserId(userId);
        if (!wallet.getId().equals(walletId))
            throw new IllegalArgumentException("You do not own this wallet");
    }

    @Transactional
    public Transaction transfer(String userId, TransferRequest req) {
        return transactionRepository.findByIdempotencyKey(req.idempotencyKey())
            .orElseGet(() -> {
                Wallet debitWallet = walletService.getByUserId(userId);
                Wallet creditWallet = walletService.getByAccountNumber(req.creditAccountNumber());

                if (debitWallet.getAccountNumber().equals(req.creditAccountNumber()))
                    throw new IllegalArgumentException("Cannot transfer to your own wallet");

                fraudEngine.evaluate(req, debitWallet.getId());
                kycService.enforceTransferLimits(userId, req.amount());

                Transaction tx = executeTransfer(debitWallet, creditWallet, req);
                fraudEventPublisher.publishForGraphAnalysis(req, debitWallet.getId(), creditWallet.getId());
                auditService.log(userId, "TRANSFER", "Transaction", tx.getId().toString(),
                    "amount=" + req.amount() + " " + req.currency() + " to=" + req.creditAccountNumber());
                return tx;
            });
    }

    @Transactional
    public Transaction reverse(String userId, UUID transactionId) {
        Transaction tx = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new IllegalArgumentException("Transaction not found"));

        Wallet myWallet = walletService.getByUserId(userId);
        if (!myWallet.getId().equals(tx.getDebitWalletId()))
            throw new IllegalArgumentException("You do not own the debit wallet of this transaction");

        List<UUID> lockOrder = List.of(tx.getDebitWalletId(), tx.getCreditWalletId())
            .stream().sorted(Comparator.comparing(UUID::toString)).toList();

        Wallet first = walletService.getByIdWithLock(lockOrder.get(0));
        Wallet second = walletService.getByIdWithLock(lockOrder.get(1));

        Wallet debitWallet = first.getId().equals(tx.getDebitWalletId()) ? first : second;
        Wallet creditWallet = first.getId().equals(tx.getCreditWalletId()) ? first : second;

        tx.reverse();
        debitWallet.credit(tx.getMoney());
        creditWallet.debit(tx.getMoney());
        ledgerService.recordTransfer(tx.getId(), creditWallet.getId(), debitWallet.getId(), tx.getMoney());
        auditService.log(userId, "REVERSAL", "Transaction", tx.getId().toString(),
            "reversed amount=" + tx.getMoney().getAmount());

        return transactionRepository.save(tx);
    }

    public List<Transaction> history(String userId) {
        Wallet wallet = walletService.getByUserId(userId);
        return transactionRepository
            .findByDebitWalletIdOrCreditWalletIdOrderByCreatedAtDesc(wallet.getId(), wallet.getId());
    }

    private Transaction executeTransfer(Wallet debitWallet, Wallet creditWallet, TransferRequest req) {
        Money money = new Money(req.amount(), req.currency());

        // Deterministic lock ordering — always acquire in UUID-sorted order to prevent deadlocks
        List<UUID> lockOrder = List.of(debitWallet.getId(), creditWallet.getId())
            .stream().sorted(Comparator.comparing(UUID::toString)).toList();

        Wallet first = walletService.getByIdWithLock(lockOrder.get(0));
        Wallet second = walletService.getByIdWithLock(lockOrder.get(1));

        Wallet lockedDebit = first.getId().equals(debitWallet.getId()) ? first : second;
        Wallet lockedCredit = first.getId().equals(creditWallet.getId()) ? first : second;

        if (!lockedDebit.isActive() || !lockedCredit.isActive())
            throw new IllegalStateException("One or both wallets are not active");

        Transaction tx = transactionRepository.save(
            new Transaction(req.idempotencyKey(), lockedDebit.getId(), lockedCredit.getId(), money, req.reference())
        );

        try {
            lockedDebit.debit(money);
            lockedCredit.credit(money);
            ledgerService.recordTransfer(tx.getId(), lockedDebit.getId(), lockedCredit.getId(), money);
            tx.complete();
        } catch (Exception e) {
            tx.fail();
            throw e;
        }

        return transactionRepository.save(tx);
    }
}
