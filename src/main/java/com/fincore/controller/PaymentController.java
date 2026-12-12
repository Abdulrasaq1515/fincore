package com.fincore.controller;

import com.fincore.common.ApiResponse;
import com.fincore.dto.DepositRequest;
import com.fincore.dto.PaymentResponse;
import com.fincore.dto.PayoutRequest;
import com.fincore.service.PaymentService;
import com.fincore.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final WalletService walletService;

    @PostMapping("/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> deposit(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody DepositRequest request
    ) {
        return ApiResponse.ok(PaymentResponse.from(paymentService.deposit(userId, request)));
    }

    @PostMapping("/payout")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> payout(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody PayoutRequest request
    ) {
        return ApiResponse.ok(PaymentResponse.from(paymentService.payout(userId, request)));
    }

    @GetMapping("/history")
    public ApiResponse<List<PaymentResponse>> history(@AuthenticationPrincipal String userId) {
        var wallet = walletService.getByUserId(userId);
        var responses = paymentService.history(wallet.getId())
            .stream()
            .map(PaymentResponse::from)
            .toList();
        return ApiResponse.ok(responses);
    }
}
