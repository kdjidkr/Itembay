package com.itembay.shop.domain.wallet.controller;

import com.itembay.shop.domain.wallet.dto.CashTransferRequest;
import com.itembay.shop.domain.wallet.dto.CashTransferResponse;
import com.itembay.shop.domain.wallet.dto.WalletBalanceResponse;
import com.itembay.shop.domain.wallet.dto.WalletTransactionResponse;
import com.itembay.shop.domain.wallet.entity.TransactionType;
import com.itembay.shop.domain.wallet.service.WalletService;
import com.itembay.shop.global.common.ApiResponse;
import com.itembay.shop.global.common.PageResponse;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<WalletBalanceResponse>> getMyWallet(
            @AuthenticationPrincipal AuthMemberPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(walletService.getMyWallet(principal.memberId())));
    }

    @PostMapping("/transfers")
    public ResponseEntity<ApiResponse<CashTransferResponse>> transferCash(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @Valid @RequestBody CashTransferRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(walletService.transferCash(principal.memberId(), request)));
    }

    @GetMapping("/me/transactions")
    public ResponseEntity<ApiResponse<PageResponse<WalletTransactionResponse>>> getMyTransactions(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                walletService.getMyTransactions(principal.memberId(), type, startDate, endDate, page, size)
        ));
    }
}
