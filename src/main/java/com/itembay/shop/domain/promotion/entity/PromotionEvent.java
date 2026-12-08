package com.itembay.shop.domain.promotion.entity;

import com.itembay.shop.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "promotion_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromotionEvent extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "banner_message", nullable = false, length = 300)
    private String bannerMessage;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PromotionStatus status;

    @Builder
    public PromotionEvent(
            String title,
            String bannerMessage,
            LocalDate startDate,
            LocalDate endDate,
            PromotionStatus status
    ) {
        this.title = title;
        this.bannerMessage = bannerMessage;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status != null ? status : PromotionStatus.ACTIVE;
    }
}
