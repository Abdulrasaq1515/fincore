package com.fincore.ledger;

import com.fincore.common.Money;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
@Getter
@NoArgsConstructor
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID transactionId;

    @Column(nullable = false)
    private UUID walletId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EntryType type;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false)),
        @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false))
    })
    private Money money;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public LedgerEntry(UUID transactionId, UUID walletId, EntryType type, Money money) {
        this.transactionId = transactionId;
        this.walletId = walletId;
        this.type = type;
        this.money = money;
        this.createdAt = Instant.now();
    }
}
