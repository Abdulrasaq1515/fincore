package com.fincore.payment;

import java.math.BigDecimal;

public interface PspClient {
    PspResponse deposit(String reference, BigDecimal amount, String currency);
    PspResponse payout(String reference, BigDecimal amount, String currency, String accountNumber, String bankCode);
    String getName();
}
