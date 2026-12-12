package com.fincore.service;

import com.fincore.model.Wallet;
import com.fincore.repository.WalletRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final AccountNumberGenerator accountNumberGenerator;
    private final EntityManager entityManager;

    @Transactional
    public Wallet create(String userId, String currency) {
        if (walletRepository.findByUserId(userId).isPresent())
            throw new IllegalStateException("Wallet already exists for user");
        String accountNumber = accountNumberGenerator.next();
        return walletRepository.save(new Wallet(userId, currency, accountNumber));
    }

    public Wallet getByUserId(String userId) {
        return walletRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
    }

    public Wallet getByAccountNumber(String accountNumber) {
        return walletRepository.findByAccountNumber(accountNumber)
            .orElseThrow(() -> new IllegalArgumentException("Wallet not found: " + accountNumber));
    }

    public Wallet getByIdWithLock(UUID id) {
        Wallet cached = entityManager.find(Wallet.class, id);
        if (cached != null) entityManager.detach(cached);
        return walletRepository.findByIdWithLock(id)
            .orElseThrow(() -> new IllegalArgumentException("Wallet not found: " + id));
    }

    @Transactional
    public Wallet freeze(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        wallet.freeze();
        return walletRepository.save(wallet);
    }

    @Transactional
    public Wallet activate(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        wallet.activate();
        return walletRepository.save(wallet);
    }
}
