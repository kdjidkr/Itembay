package com.itembay.shop.domain.member.dto;

public record TokenResponse(
        Long memberId,
        String accessToken,
        String refreshToken
) {
}
