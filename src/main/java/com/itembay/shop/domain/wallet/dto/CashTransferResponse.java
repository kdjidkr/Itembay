package com.itembay.shop.domain.wallet.dto;

import java.time.LocalDateTime;

public record CashTransferResponse(
        Long senderMemberId,
        Long receiverMemberId,
        long transferredAmount,
        long remainingBalance,
        LocalDateTime transferredAt
) {
}
