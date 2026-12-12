package com.fincore.fraud.rules;

import com.fincore.dto.TransferRequest;
import com.fincore.fraud.FraudResult;
import com.fincore.fraud.FraudRule;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class VelocityRule implements FraudRule {

    private final StringRedisTemplate redis;

    @Value("${fincore.fraud.velocity.max-per-hour:20}")
    private int maxTransfersPerHour;

    @Override
    public FraudResult evaluate(TransferRequest request, UUID debitWalletId) {
        String key = "velocity:" + debitWalletId;
        Long count = redis.opsForValue().increment(key);
        if (count == 1) redis.expire(key, Duration.ofHours(1));
        if (count > maxTransfersPerHour)
            return FraudResult.block("Velocity limit exceeded");
        return FraudResult.pass();
    }
}
