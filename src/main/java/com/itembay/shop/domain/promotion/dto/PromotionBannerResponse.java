package com.itembay.shop.domain.promotion.dto;

import java.time.LocalDate;

public record PromotionBannerResponse(
        Long promotionId,
        String title,
        String bannerMessage,
        LocalDate startDate,
        LocalDate endDate,
        long participantCount
) {
}
