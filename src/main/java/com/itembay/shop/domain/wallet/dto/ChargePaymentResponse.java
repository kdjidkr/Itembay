package com.itembay.shop.domain.wallet.dto;

import com.itembay.shop.domain.wallet.entity.PaymentStatus;
import java.time.LocalDateTime;

public record ChargePaymentResponse(
        Long paymentId,
        String merchantUid,
        String pgTid,
        long amount,
        PaymentStatus status,
        LocalDateTime createdAt
) {
}
