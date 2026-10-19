package com.fincore.fraud.rules;

import com.fincore.fraud.FraudResult;
import com.fincore.fraud.FraudRule;
import com.fincore.transfer.TransferRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class VelocityRule implements FraudRule {

    private final StringRedisTemplate redis;
    private static final int MAX_TRANSFERS_PER_HOUR = 20;

    @Override
    public FraudResult evaluate(TransferRequest request, UUID debitWalletId) {
        String key = "velocity:" + debitWalletId;
        Long count = redis.opsForValue().increment(key);
        if (count == 1) redis.expire(key, Duration.ofHours(1));
        if (count > MAX_TRANSFERS_PER_HOUR)
            return FraudResult.block("Velocity limit exceeded");
        return FraudResult.pass();
    }
}
