package com.fincore.service;

import com.fincore.common.Money;
import com.fincore.model.EntryType;
import com.fincore.model.LedgerEntry;
import com.fincore.repository.LedgerRepository;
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
