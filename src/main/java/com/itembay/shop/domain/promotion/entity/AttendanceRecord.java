package com.itembay.shop.domain.promotion.entity;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "attendance_records")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AttendanceRecord extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id", nullable = false)
    private PromotionEvent promotion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "streak_day", nullable = false)
    private int streakDay;

    @Column(name = "reward_item_code", nullable = false, length = 60)
    private String rewardItemCode;

    @Column(name = "reward_point", nullable = false)
    private int rewardPoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttendanceStatus status;

    @Column(length = 255)
    private String note;

    @Column(name = "mail_receipt_id", length = 80)
    private String mailReceiptId;

    @Builder
    public AttendanceRecord(
            PromotionEvent promotion,
            Member member,
            LocalDate attendanceDate,
            int streakDay,
            String rewardItemCode,
            int rewardPoint,
            String mailReceiptId
    ) {
        this.promotion = promotion;
        this.member = member;
        this.attendanceDate = attendanceDate;
        this.streakDay = streakDay;
        this.rewardItemCode = rewardItemCode;
        this.rewardPoint = rewardPoint;
        this.status = AttendanceStatus.VALID;
        this.mailReceiptId = mailReceiptId;
    }

    public void attachMailReceipt(String mailReceiptId) {
        this.mailReceiptId = mailReceiptId;
    }

    public void invalidate(String reasonNote) {
        this.status = AttendanceStatus.INVALIDATED;
        this.note = reasonNote;
    }
}
