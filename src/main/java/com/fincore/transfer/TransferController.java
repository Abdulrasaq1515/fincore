package com.fincore.transfer;

import com.fincore.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Transaction> transfer(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody TransferRequest request
    ) {
        return ApiResponse.ok(transferService.transfer(userId, request));
    }

    @PostMapping("/{transactionId}/reverse")
    public ApiResponse<Transaction> reverse(
        @AuthenticationPrincipal String userId,
        @PathVariable UUID transactionId
    ) {
        return ApiResponse.ok(transferService.reverse(userId, transactionId));
    }

    @GetMapping
    public ApiResponse<List<Transaction>> history(@AuthenticationPrincipal String userId) {
        return ApiResponse.ok(transferService.history(userId));
    }
}
