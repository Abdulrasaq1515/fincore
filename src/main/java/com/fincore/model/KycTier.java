package com.fincore.model;

import java.math.BigDecimal;

public enum KycTier {
    TIER_1(new BigDecimal("50000"), new BigDecimal("300000")),
    TIER_2(new BigDecimal("200000"), new BigDecimal("500000")),
    TIER_3(new BigDecimal("5000000"), new BigDecimal("10000000"));

    public final BigDecimal singleLimit;
    public final BigDecimal dailyLimit;

    KycTier(BigDecimal singleLimit, BigDecimal dailyLimit) {
        this.singleLimit = singleLimit;
        this.dailyLimit = dailyLimit;
    }
}
