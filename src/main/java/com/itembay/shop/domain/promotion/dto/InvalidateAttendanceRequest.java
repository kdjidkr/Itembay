package com.itembay.shop.domain.promotion.dto;

import jakarta.validation.constraints.NotBlank;

public record InvalidateAttendanceRequest(
        @NotBlank String note
) {
}
