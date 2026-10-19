package com.fincore.ledger;

import com.fincore.common.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerService {

    private final LedgerRepository ledgerRepository;

    public void recordTransfer(UUID transactionId, UUID debitWalletId, UUID creditWalletId, Money money) {
        ledgerRepository.save(new LedgerEntry(transactionId, debitWalletId, EntryType.DEBIT, money));
        ledgerRepository.save(new LedgerEntry(transactionId, creditWalletId, EntryType.CREDIT, money));
    }

    public List<LedgerEntry> getWalletHistory(UUID walletId) {
        return ledgerRepository.findByWalletIdOrderByCreatedAtDesc(walletId);
    }
}
