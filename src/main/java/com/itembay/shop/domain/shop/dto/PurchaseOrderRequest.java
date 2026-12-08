package com.itembay.shop.domain.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PurchaseOrderRequest(
        @NotNull Long productId,
        @Min(1) @Max(10) int quantity,
        Long memberCouponId,
        @NotBlank String gameCharacterId
) {
}
