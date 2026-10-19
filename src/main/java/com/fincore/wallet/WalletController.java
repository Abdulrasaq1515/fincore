package com.fincore.wallet;

import com.fincore.common.ApiResponse;
import com.fincore.ledger.LedgerEntry;
import com.fincore.ledger.LedgerService;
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
    public ApiResponse<Wallet> create(
        @AuthenticationPrincipal String userId,
        @RequestParam String currency
    ) {
        return ApiResponse.ok(walletService.create(userId, currency));
    }

    @GetMapping("/me")
    public ApiResponse<Wallet> get(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(walletService.getByUserId(userId));
    }

    /** Resolve a 10-digit account number — used before initiating a transfer to confirm the recipient */
    @GetMapping("/resolve/{accountNumber}")
    public ApiResponse<Wallet> resolve(@PathVariable String accountNumber) {
        return ApiResponse.ok(walletService.getByAccountNumber(accountNumber));
    }

    @GetMapping("/me/ledger")
    public ApiResponse<List<LedgerEntry>> ledger(@AuthenticationPrincipal String userId) {
        var wallet = walletService.getByUserId(userId);
        return ApiResponse.ok(ledgerService.getWalletHistory(wallet.getId()));
    }

    @PostMapping("/me/freeze")
    @Secured("ROLE_ADMIN")
    public ApiResponse<Wallet> freeze(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(walletService.freeze(userId));
    }

    @PostMapping("/me/activate")
    @Secured("ROLE_ADMIN")
    public ApiResponse<Wallet> activate(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(walletService.activate(userId));
    }
}
