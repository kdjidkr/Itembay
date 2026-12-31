package com.itembay.shop.domain.wallet.controller;

import com.itembay.shop.domain.wallet.dto.ChargePaymentRequest;
import com.itembay.shop.domain.wallet.dto.ChargePaymentResponse;
import com.itembay.shop.domain.wallet.dto.PaymentReceiptResponse;
import com.itembay.shop.domain.wallet.dto.PgWebhookRequest;
import com.itembay.shop.domain.wallet.service.PaymentService;
import com.itembay.shop.global.common.ApiResponse;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/charges")
    public ResponseEntity<ApiResponse<ChargePaymentResponse>> requestCharge(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @Valid @RequestBody ChargePaymentRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(paymentService.requestCharge(principal.memberId(), request)));
    }

    @PostMapping("/webhooks/pg")
    public ResponseEntity<ApiResponse<Void>> handlePgWebhook(
            @Valid @RequestBody PgWebhookRequest request
    ) {
        paymentService.handlePgWebhook(request);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/{paymentId}/receipt")
    public ResponseEntity<ApiResponse<PaymentReceiptResponse>> getReceipt(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @PathVariable Long paymentId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getReceipt(principal.isAdmin(), principal.memberId(), paymentId)));
    }
}
