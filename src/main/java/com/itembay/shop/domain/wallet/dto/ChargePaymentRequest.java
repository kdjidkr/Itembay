package com.itembay.shop.domain.wallet.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ChargePaymentRequest(
        @NotNull @Min(1000) Long amount,
        String paymentMethod
) {
}
