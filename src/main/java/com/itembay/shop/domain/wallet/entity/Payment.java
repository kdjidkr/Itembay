package com.itembay.shop.domain.wallet.entity;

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
import java.time.LocalDateTime;
import java.util.Objects;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "payments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "merchant_uid", nullable = false, unique = true, length = 80)
    private String merchantUid;

    @Column(name = "pg_tid", length = 80)
    private String pgTid;

    @Column(nullable = false)
    private long amount;

    @Column(name = "payment_method", nullable = false, length = 30)
    private String paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Builder
    public Payment(Member member, String merchantUid, long amount, String paymentMethod) {
        this.member = member;
        this.merchantUid = merchantUid;
        this.amount = amount;
        this.paymentMethod = paymentMethod != null ? paymentMethod : "CARD";
        this.status = PaymentStatus.READY;
    }

    public void attachPgTid(String pgTid) {
        this.pgTid = pgTid;
    }

    public void markPaid(String pgTid) {
        this.pgTid = pgTid;
        this.status = PaymentStatus.PAID;
        this.paidAt = LocalDateTime.now();
    }

    public void markFailed() {
        this.status = PaymentStatus.FAILED;
    }

    public boolean isOwnedBy(Long memberId) {
        return Objects.equals(this.member.getId(), memberId);
    }
}
