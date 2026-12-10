package com.itembay.shop.domain.member.dto;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.entity.MemberRole;
import com.itembay.shop.domain.member.entity.MemberStatus;
import com.itembay.shop.domain.shop.dto.OrderDetailResponse;

import java.time.LocalDateTime;
import java.util.List;

public record MemberResponse(
        String email,
        String gameNickname,
        String phoneNumber,
        String refundBankName,
        String refundAccountNumber,
        MemberRole role,
        LocalDateTime createdAt
) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getEmail(),
                member.getGameNickname(),
                member.getPhoneNumber(),
                member.getRefundBankName(),
                member.getRefundAccountNumber(),
                member.getRole(),
                member.getCreatedAt()
        );
    }
}