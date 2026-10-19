package com.fincore.fraud;

import com.fincore.compliance.AuditService;
import com.fincore.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class FraudGraphConsumer {

    private final AuditService auditService;

    @RabbitListener(queues = RabbitConfig.FRAUD_QUEUE)
    public void analyze(FraudEventPublisher.FraudEvent event) {
        log.info("Graph analysis: debit={} credit={} amount={}",
            event.debitWalletId(), event.creditWalletId(), event.request().amount());

        if (isSuspiciousPattern(event)) {
            auditService.log(
                event.debitWalletId().toString(),
                "FRAUD_FLAG",
                "Transaction",
                event.request().idempotencyKey(),
                "Graph analysis: suspicious round-number large transfer pattern"
            );
            log.warn("FRAUD FLAG: wallet {} flagged for review", event.debitWalletId());
        }
    }

    private boolean isSuspiciousPattern(FraudEventPublisher.FraudEvent event) {
        return event.request().amount().stripTrailingZeros().scale() <= 0
            && event.request().amount().compareTo(new BigDecimal("1000000")) >= 0;
    }
}
