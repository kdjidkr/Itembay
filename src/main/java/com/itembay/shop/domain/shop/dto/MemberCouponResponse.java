package com.itembay.shop.domain.shop.dto;

import com.itembay.shop.domain.shop.entity.DiscountType;
import com.itembay.shop.domain.shop.entity.MemberCoupon;
import com.itembay.shop.domain.shop.entity.MemberCouponStatus;
import java.time.LocalDateTime;

public record MemberCouponResponse(
        Long memberCouponId,
        Long couponEventId,
        String title,
        DiscountType discountType,
        long discountValue,
        long minOrderAmount,
        MemberCouponStatus status,
        LocalDateTime issuedAt,
        LocalDateTime expiredAt,
        LocalDateTime usedAt
) {
    public static MemberCouponResponse from(MemberCoupon mc) {
        return new MemberCouponResponse(
                mc.getId(),
                mc.getCouponEvent().getId(),
                mc.getCouponEvent().getTitle(),
                mc.getCouponEvent().getDiscountType(),
                mc.getCouponEvent().getDiscountValue(),
                mc.getCouponEvent().getMinOrderAmount(),
                mc.getStatus(),
                mc.getIssuedAt(),
                mc.getExpiredAt(),
                mc.getUsedAt()
        );
    }
}
