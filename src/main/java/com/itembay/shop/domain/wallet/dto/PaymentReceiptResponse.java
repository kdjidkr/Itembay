package com.itembay.shop.domain.wallet.dto;

import com.itembay.shop.domain.wallet.entity.PaymentStatus;
import java.time.LocalDateTime;

public record PaymentReceiptResponse(
        Long paymentId,
        String merchantUid,
        String pgTid,
        long amount,
        String paymentMethod,
        PaymentStatus status,
        LocalDateTime paidAt,
        String payerEmail,
        String payerNickname,
        String refundBankName,
        String refundAccountNumber
) {
}
