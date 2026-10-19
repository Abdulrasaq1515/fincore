package com.fincore.payment;

import com.fincore.common.ApiResponse;
import com.fincore.wallet.WalletService;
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
    public ApiResponse<PaymentTransaction> deposit(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody DepositRequest request
    ) {
        return ApiResponse.ok(paymentService.deposit(userId, request));
    }

    @PostMapping("/payout")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentTransaction> payout(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody PayoutRequest request
    ) {
        return ApiResponse.ok(paymentService.payout(userId, request));
    }

    @GetMapping("/history")
    public ApiResponse<List<PaymentTransaction>> history(@AuthenticationPrincipal String userId) {
        var wallet = walletService.getByUserId(userId);
        return ApiResponse.ok(paymentService.history(wallet.getId()));
    }
}
