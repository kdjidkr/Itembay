package com.itembay.shop.domain.wallet.dto;

import jakarta.validation.constraints.NotNull;

public record CashTransferRequest(
        @NotNull Long receiverMemberId,
        @NotNull Long amount,
        String message
) {
}
