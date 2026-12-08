package com.itembay.shop.domain.shop.entity;

import com.itembay.shop.global.common.BaseTimeEntity;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "coupon_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CouponEvent extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private DiscountType discountType;

    @Column(name = "discount_value", nullable = false)
    private long discountValue;

    @Column(name = "min_order_amount", nullable = false)
    private long minOrderAmount;

    @Column(name = "total_quantity", nullable = false)
    private int totalQuantity;

    @Column(name = "issued_quantity", nullable = false)
    private int issuedQuantity;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Column(name = "valid_days", nullable = false)
    private int validDays;

    @Builder
    public CouponEvent(
            String title,
            DiscountType discountType,
            long discountValue,
            long minOrderAmount,
            int totalQuantity,
            LocalDateTime startAt,
            LocalDateTime endAt,
            int validDays
    ) {
        this.title = title;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.minOrderAmount = minOrderAmount;
        this.totalQuantity = totalQuantity;
        this.issuedQuantity = 0;
        this.startAt = startAt;
        this.endAt = endAt;
        this.validDays = validDays > 0 ? validDays : 7;
    }

    public void issueOne() {
        if (this.issuedQuantity >= this.totalQuantity) {
            throw new BusinessException(ErrorCode.COUPON_EXHAUSTED);
        }
        this.issuedQuantity += 1;
    }

    public long calculateDiscount(long orderAmount) {
        if (this.discountType == DiscountType.PERCENT) {
            return (orderAmount * this.discountValue) / 100L;
        }
        return this.discountValue;
    }
}
