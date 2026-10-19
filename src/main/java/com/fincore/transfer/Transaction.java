package com.fincore.transfer;

import com.fincore.common.Money;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
@Getter
@NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    @Column(nullable = false)
    private UUID debitWalletId;

    @Column(nullable = false)
    private UUID creditWalletId;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false)),
        @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false))
    })
    private Money money;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    private String reference;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Transaction(String idempotencyKey, UUID debitWalletId, UUID creditWalletId, Money money, String reference) {
        this.idempotencyKey = idempotencyKey;
        this.debitWalletId = debitWalletId;
        this.creditWalletId = creditWalletId;
        this.money = money;
        this.reference = reference;
        this.status = TransactionStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void complete() { this.status = TransactionStatus.COMPLETED; }
    public void fail() { this.status = TransactionStatus.FAILED; }
    public void reverse() {
        if (this.status != TransactionStatus.COMPLETED)
            throw new IllegalStateException("Only completed transactions can be reversed");
        this.status = TransactionStatus.REVERSED;
    }
}
