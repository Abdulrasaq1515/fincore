package com.fincore.controller;

import com.fincore.common.ApiResponse;
import com.fincore.dto.TransactionResponse;
import com.fincore.dto.TransferRequest;
import com.fincore.service.TransferService;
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
    public ApiResponse<TransactionResponse> transfer(
        @AuthenticationPrincipal String userId,
        @Valid @RequestBody TransferRequest request
    ) {
        return ApiResponse.ok(TransactionResponse.from(transferService.transfer(userId, request)));
    }

    @PostMapping("/{transactionId}/reverse")
    public ApiResponse<TransactionResponse> reverse(
        @AuthenticationPrincipal String userId,
        @PathVariable UUID transactionId
    ) {
        return ApiResponse.ok(TransactionResponse.from(transferService.reverse(userId, transactionId)));
    }

    @GetMapping
    public ApiResponse<List<TransactionResponse>> history(@AuthenticationPrincipal String userId) {
        var responses = transferService.history(userId)
            .stream()
            .map(TransactionResponse::from)
            .toList();
        return ApiResponse.ok(responses);
    }
}
