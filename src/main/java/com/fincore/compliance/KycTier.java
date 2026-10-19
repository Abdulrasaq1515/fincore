package com.fincore.compliance;

import java.math.BigDecimal;

public enum KycTier {
    TIER_1(new BigDecimal("50000"), new BigDecimal("300000")),    // CBN Tier 1: 50k single, 300k daily
    TIER_2(new BigDecimal("200000"), new BigDecimal("500000")),   // CBN Tier 2: 200k single, 500k daily
    TIER_3(new BigDecimal("5000000"), new BigDecimal("10000000")); // CBN Tier 3: 5M single, 10M daily

    public final BigDecimal singleLimit;
    public final BigDecimal dailyLimit;

    KycTier(BigDecimal singleLimit, BigDecimal dailyLimit) {
        this.singleLimit = singleLimit;
        this.dailyLimit = dailyLimit;
    }
}
