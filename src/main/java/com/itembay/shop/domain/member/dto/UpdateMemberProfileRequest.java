package com.itembay.shop.domain.member.dto;

import jakarta.validation.constraints.Size;

public record UpdateMemberProfileRequest(
        @Size(min = 2, max = 20) String gameNickname,
        String phoneNumber,
        String refundBankName,
        String refundAccountNumber
) {
}
