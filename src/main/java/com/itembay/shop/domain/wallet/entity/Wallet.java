package com.itembay.shop.domain.wallet.entity;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.global.common.BaseTimeEntity;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "wallets")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Wallet extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false, unique = true)
    private Member member;

    @Column(nullable = false)
    private long balance;

    public Wallet(Member member) {
        this.member = member;
        this.balance = 0L;
    }

    public Wallet(Member member, long initialBalance) {
        this.member = member;
        this.balance = initialBalance;
    }

    public void addBalance(long amount) {
        this.balance += amount;
    }

    public void deductBalance(long amount) {
        if (amount < 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "음수는 계좌에서 차감할 수 없습니다.");
        }

        if (this.balance < amount) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_BALANCE);
        }
        this.balance -= amount;
    }
}
