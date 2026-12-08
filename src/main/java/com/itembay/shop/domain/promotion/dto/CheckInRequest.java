package com.itembay.shop.domain.promotion.dto;

import jakarta.validation.constraints.NotBlank;

public record CheckInRequest(
        @NotBlank String gameCharacterId
) {
}
