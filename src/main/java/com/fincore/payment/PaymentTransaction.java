package com.fincore.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_transactions")
@Getter
@NoArgsConstructor
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    @Column(nullable = false)
    private UUID walletId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentType type;

    @Column(nullable = false, precision = 20, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    private String pspName;
    private String pspReference;
    private String accountNumber;
    private String bankCode;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public PaymentTransaction(String idempotencyKey, UUID walletId, PaymentType type,
                               BigDecimal amount, String currency) {
        this.idempotencyKey = idempotencyKey;
        this.walletId = walletId;
        this.type = type;
        this.amount = amount;
        this.currency = currency;
        this.status = PaymentStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void complete(String pspName, String pspReference) {
        this.pspName = pspName;
        this.pspReference = pspReference;
        this.status = PaymentStatus.COMPLETED;
    }

    public void fail() { this.status = PaymentStatus.FAILED; }

    public void setPayoutDetails(String accountNumber, String bankCode) {
        this.accountNumber = accountNumber;
        this.bankCode = bankCode;
    }
}
