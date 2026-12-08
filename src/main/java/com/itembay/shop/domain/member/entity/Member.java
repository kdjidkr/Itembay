package com.itembay.shop.domain.member.entity;

import com.itembay.shop.global.common.BaseTimeEntity;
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
@Table(name = "members")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "game_nickname", nullable = false, length = 40)
    private String gameNickname;

    @Column(name = "phone_number", nullable = false, length = 100)
    private String phoneNumber;

    @Column(name = "refund_bank_name", length = 40)
    private String refundBankName;

    @Column(name = "refund_account_number", length = 120)
    private String refundAccountNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Builder
    public Member(
            String email,
            String passwordHash,
            String gameNickname,
            String phoneNumber,
            String refundBankName,
            String refundAccountNumber,
            MemberRole role
    ) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.gameNickname = gameNickname;
        this.phoneNumber = phoneNumber;
        this.refundBankName = refundBankName;
        this.refundAccountNumber = refundAccountNumber;
        this.role = role != null ? role : MemberRole.USER;
        this.status = MemberStatus.ACTIVE;
    }

    public void updateProfile(
            String gameNickname,
            String phoneNumber,
            String refundBankName,
            String refundAccountNumber
    ) {
        if (gameNickname != null && !gameNickname.isBlank()) {
            this.gameNickname = gameNickname;
        }
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            this.phoneNumber = phoneNumber;
        }
        this.refundBankName = refundBankName;
        this.refundAccountNumber = refundAccountNumber;
    }

    public void withdraw() {
        this.status = MemberStatus.WITHDRAWN;
        this.deletedAt = LocalDateTime.now();
    }

    public boolean isWithdrawn() {
        return this.status == MemberStatus.WITHDRAWN || this.deletedAt != null;
    }
}
