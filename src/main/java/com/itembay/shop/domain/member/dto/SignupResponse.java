package com.itembay.shop.domain.member.dto;

import java.time.LocalDateTime;

public record SignupResponse(
        Long memberId,
        String email,
        String gameNickname,
        LocalDateTime createdAt
) {
}
