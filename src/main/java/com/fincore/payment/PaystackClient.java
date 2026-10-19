package com.fincore.payment;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class PaystackClient implements PspClient {

    @Override
    @CircuitBreaker(name = "paystack", fallbackMethod = "fallback")
    public PspResponse deposit(String reference, BigDecimal amount, String currency) {
        // TODO: integrate Paystack API
        log.info("Paystack deposit: ref={} amount={}", reference, amount);
        return new PspResponse(true, "PST_" + reference, "success");
    }

    @Override
    @CircuitBreaker(name = "paystack", fallbackMethod = "payoutFallback")
    public PspResponse payout(String reference, BigDecimal amount, String currency, String accountNumber, String bankCode) {
        // TODO: integrate Paystack transfer API
        log.info("Paystack payout: ref={} amount={}", reference, amount);
        return new PspResponse(true, "PST_" + reference, "success");
    }

    public PspResponse fallback(String reference, BigDecimal amount, String currency, Throwable t) {
        log.warn("Paystack deposit circuit open, ref={}", reference);
        return new PspResponse(false, null, "PSP unavailable");
    }

    public PspResponse payoutFallback(String reference, BigDecimal amount, String currency, String accountNumber, String bankCode, Throwable t) {
        log.warn("Paystack payout circuit open, ref={}", reference);
        return new PspResponse(false, null, "PSP unavailable");
    }

    @Override
    public String getName() { return "paystack"; }
}
