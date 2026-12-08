package com.itembay.shop.domain.promotion.dto;

import java.time.LocalDate;

public record CheckInResponse(
        Long attendanceId,
        Long promotionId,
        LocalDate attendanceDate,
        int streakDay,
        String rewardItemCode,
        int rewardPoint,
        String mailReceiptId
) {
}
