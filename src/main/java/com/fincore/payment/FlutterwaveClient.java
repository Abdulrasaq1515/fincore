package com.fincore.payment;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class FlutterwaveClient implements PspClient {

    @Override
    @CircuitBreaker(name = "flutterwave", fallbackMethod = "fallback")
    public PspResponse deposit(String reference, BigDecimal amount, String currency) {
        // TODO: integrate Flutterwave Collect API
        log.info("Flutterwave deposit: ref={} amount={}", reference, amount);
        return new PspResponse(true, "FLW_" + reference, "success");
    }

    @Override
    @CircuitBreaker(name = "flutterwave", fallbackMethod = "payoutFallback")
    public PspResponse payout(String reference, BigDecimal amount, String currency, String accountNumber, String bankCode) {
        // TODO: integrate Flutterwave Transfer API
        log.info("Flutterwave payout: ref={} amount={}", reference, amount);
        return new PspResponse(true, "FLW_" + reference, "success");
    }

    public PspResponse fallback(String reference, BigDecimal amount, String currency, Throwable t) {
        log.warn("Flutterwave deposit circuit open, ref={}", reference);
        return new PspResponse(false, null, "PSP unavailable");
    }

    public PspResponse payoutFallback(String reference, BigDecimal amount, String currency,
                                      String accountNumber, String bankCode, Throwable t) {
        log.warn("Flutterwave payout circuit open, ref={}", reference);
        return new PspResponse(false, null, "PSP unavailable");
    }

    @Override
    public String getName() { return "flutterwave"; }
}
