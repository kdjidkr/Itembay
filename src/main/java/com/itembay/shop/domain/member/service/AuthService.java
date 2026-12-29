package com.itembay.shop.domain.member.service;

import com.itembay.shop.domain.member.dto.LoginRequest;
import com.itembay.shop.domain.member.dto.ReissueRequest;
import com.itembay.shop.domain.member.dto.SignupRequest;
import com.itembay.shop.domain.member.dto.SignupResponse;
import com.itembay.shop.domain.member.dto.TokenResponse;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.entity.MemberRole;
import com.itembay.shop.domain.member.entity.RefreshToken;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.member.repository.RefreshTokenRepository;
import com.itembay.shop.domain.wallet.entity.Wallet;
import com.itembay.shop.domain.wallet.repository.WalletRepository;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import com.itembay.shop.global.security.JwtProperties;
import com.itembay.shop.global.security.JwtTokenProvider;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final WalletRepository walletRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        Member member = Member.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .gameNickname(request.gameNickname())
                .phoneNumber(request.phoneNumber())
                .refundBankName(request.refundBankName())
                .refundAccountNumber(request.refundAccountNumber())
                .role(MemberRole.USER)
                .build();

        Member saved = memberRepository.save(member);
        walletRepository.save(new Wallet(saved));

        return new SignupResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getGameNickname(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        Member member = memberRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        if (member.isWithdrawn()) {
            throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        }

        if (!passwordEncoder.matches(request.password(), member.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        String accessToken = jwtTokenProvider.createAccessToken(
                member.getId(),
                member.getEmail(),
                member.getRole().name()
        );
        String refreshTokenValue = jwtTokenProvider.createRefreshToken(
                member.getId(),
                member.getEmail(),
                member.getRole().name()
        );

        LocalDateTime expiresAt = LocalDateTime.now()
                .plus(Duration.ofMillis(jwtProperties.refreshTokenValidityMs()));

        refreshTokenRepository.findByMemberId(member.getId())
                .ifPresentOrElse(
                        existing -> existing.rotate(refreshTokenValue, expiresAt),
                        () -> refreshTokenRepository.save(new RefreshToken(member.getId(), refreshTokenValue, expiresAt))
                );

        return new TokenResponse(member.getId(), accessToken, refreshTokenValue);
    }

    @Transactional
    public TokenResponse reissue(ReissueRequest request) {
        String rawToken = request.refreshToken();
        if (!jwtTokenProvider.validateToken(rawToken) || !jwtTokenProvider.isRefreshToken(rawToken)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        RefreshToken stored = refreshTokenRepository.findByTokenValue(rawToken)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (stored.isExpired()) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        AuthMemberPrincipal principal = jwtTokenProvider.getPrincipal(rawToken);
        Member member = memberRepository.findById(principal.memberId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        if (member.isWithdrawn()) {
            throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        }

        String newAccessToken = jwtTokenProvider.createAccessToken(
                member.getId(),
                member.getEmail(),
                member.getRole().name()
        );
        String newRefreshToken = jwtTokenProvider.createRefreshToken(
                member.getId(),
                member.getEmail(),
                member.getRole().name()
        );

        LocalDateTime newExpiresAt = LocalDateTime.now()
                .plus(Duration.ofMillis(jwtProperties.refreshTokenValidityMs()));
        stored.rotate(newRefreshToken, newExpiresAt);

        return new TokenResponse(member.getId(), newAccessToken, newRefreshToken);
    }
}
