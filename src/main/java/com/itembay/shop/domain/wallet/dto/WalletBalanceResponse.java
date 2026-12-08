package com.itembay.shop.domain.wallet.dto;

import java.time.LocalDateTime;

public record WalletBalanceResponse(
        Long walletId,
        Long memberId,
        long balance,
        LocalDateTime updatedAt
) {
}
