package com.fincore.compliance;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class KycService {

    private final KycProfileRepository kycProfileRepository;
    private final StringRedisTemplate redis;

    public KycTier getTier(String userId) {
        return kycProfileRepository.findByUserId(userId)
            .map(KycProfile::getTier)
            .orElse(KycTier.TIER_1);
    }

    public void enforceTransferLimits(String userId, BigDecimal amount) {
        KycTier tier = getTier(userId);

        if (amount.compareTo(tier.singleLimit) > 0)
            throw new IllegalStateException(
                "Amount exceeds your KYC tier single transfer limit of " + tier.singleLimit
            );

        String dailyKey = "kyc:daily:" + userId;
        // Use INCRBYFLOAT to preserve decimal precision
        Double newTotal = redis.opsForValue().increment(dailyKey, amount.doubleValue());
        if (newTotal != null && newTotal == amount.doubleValue()) {
            // Key was just created, set expiry to end of day
            redis.expire(dailyKey, Duration.ofDays(1));
        }
        if (newTotal != null && new BigDecimal(newTotal.toString()).compareTo(tier.dailyLimit) > 0) {
            // Roll back the increment
            redis.opsForValue().increment(dailyKey, -amount.doubleValue());
            throw new IllegalStateException(
                "Amount exceeds your KYC tier daily limit of " + tier.dailyLimit
            );
        }
    }

    public void ensureProfileExists(String userId) {
        kycProfileRepository.findByUserId(userId)
            .orElseGet(() -> kycProfileRepository.save(new KycProfile(userId)));
    }

    public void upgradeTier(String userId, KycTier newTier) {
        KycProfile profile = kycProfileRepository.findByUserId(userId)
            .orElseGet(() -> kycProfileRepository.save(new KycProfile(userId)));
        profile.upgradeTier(newTier);
        kycProfileRepository.save(profile);
    }
}
