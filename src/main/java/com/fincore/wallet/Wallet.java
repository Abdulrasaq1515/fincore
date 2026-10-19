package com.fincore.wallet;

import com.fincore.common.Money;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallets")
@Getter
@NoArgsConstructor
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Human-readable 10-digit account number (like a real bank account)
    @Column(nullable = false, unique = true, length = 10, updatable = false)
    private String accountNumber;

    @Column(nullable = false, unique = true)
    private String userId;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "balance_amount", nullable = false)),
        @AttributeOverride(name = "currency", column = @Column(name = "balance_currency", nullable = false))
    })
    private Money balance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WalletStatus status = WalletStatus.ACTIVE;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public Wallet(String userId, String currency, String accountNumber) {
        this.userId = userId;
        this.accountNumber = accountNumber;
        this.balance = new Money(BigDecimal.ZERO, currency);
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void credit(Money amount) {
        this.balance = this.balance.add(amount);
        this.updatedAt = Instant.now();
    }

    public void debit(Money amount) {
        Money newBalance = this.balance.subtract(amount);
        if (newBalance.isNegative()) throw new IllegalStateException("Insufficient funds");
        this.balance = newBalance;
        this.updatedAt = Instant.now();
    }

    public void freeze() { this.status = WalletStatus.FROZEN; this.updatedAt = Instant.now(); }
    public void activate() { this.status = WalletStatus.ACTIVE; this.updatedAt = Instant.now(); }

    public boolean isActive() { return this.status == WalletStatus.ACTIVE; }
}
