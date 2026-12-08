package com.itembay.shop.domain.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(min = 2, max = 20) String gameNickname,
        @NotBlank String phoneNumber,
        String refundBankName,
        String refundAccountNumber
) {
}
