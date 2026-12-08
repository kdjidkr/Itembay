package com.itembay.shop.global.security;

public record AuthMemberPrincipal(
        Long memberId,
        String email,
        String role
) {
    public boolean isAdmin() {
        return "ADMIN".equals(role) || "ROLE_ADMIN".equals(role);
    }
}
