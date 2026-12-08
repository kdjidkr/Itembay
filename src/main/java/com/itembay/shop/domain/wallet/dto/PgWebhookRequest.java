package com.itembay.shop.domain.wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PgWebhookRequest(
        @NotBlank String pgTid,
        @NotBlank String merchantUid,
        @NotNull Long amount,
        @NotBlank String status
) {
}
