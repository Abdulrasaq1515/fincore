package com.fincore.fraud;

import com.fincore.config.RabbitConfig;
import com.fincore.transfer.TransferRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FraudEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public record FraudEvent(TransferRequest request, UUID debitWalletId, UUID creditWalletId) {}

    @Async
    public void publishForGraphAnalysis(TransferRequest request, UUID debitWalletId, UUID creditWalletId) {
        rabbitTemplate.convertAndSend(RabbitConfig.FRAUD_EXCHANGE, RabbitConfig.FRAUD_QUEUE,
            new FraudEvent(request, debitWalletId, creditWalletId));
    }
}
