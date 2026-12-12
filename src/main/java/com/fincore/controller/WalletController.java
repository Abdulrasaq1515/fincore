package com.fincore.controller;

import com.fincore.common.ApiResponse;
import com.fincore.dto.LedgerEntryResponse;
import com.fincore.dto.WalletResponse;
import com.fincore.service.LedgerService;
import com.fincore.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final LedgerService ledgerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<WalletResponse> create(
        @AuthenticationPrincipal String userId,
        @RequestParam String currency
    ) {
        return ApiResponse.ok(WalletResponse.from(walletService.create(userId, currency)));
    }

    @GetMapping("/me")
    public ApiResponse<WalletResponse> get(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(WalletResponse.from(walletService.getByUserId(userId)));
    }

    @GetMapping("/resolve/{accountNumber}")
    public ApiResponse<WalletResponse> resolve(@PathVariable String accountNumber) {
        return ApiResponse.ok(WalletResponse.from(walletService.getByAccountNumber(accountNumber)));
    }

    @GetMapping("/me/ledger")
    public ApiResponse<List<LedgerEntryResponse>> ledger(@AuthenticationPrincipal String userId) {
        var wallet = walletService.getByUserId(userId);
        var entries = ledgerService.getWalletHistory(wallet.getId())
            .stream()
            .map(LedgerEntryResponse::from)
            .toList();
        return ApiResponse.ok(entries);
    }

    @PostMapping("/me/freeze")
    @Secured("ROLE_ADMIN")
    public ApiResponse<WalletResponse> freeze(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(WalletResponse.from(walletService.freeze(userId)));
    }

    @PostMapping("/me/activate")
    @Secured("ROLE_ADMIN")
    public ApiResponse<WalletResponse> activate(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(WalletResponse.from(walletService.activate(userId)));
    }
}
