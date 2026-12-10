package com.itembay.shop.domain.member.service;

import com.itembay.shop.domain.member.dto.MemberResponse;
import com.itembay.shop.domain.member.dto.UpdateMemberProfileRequest;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.member.repository.RefreshTokenRepository;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional(readOnly = true)
    public MemberResponse getMyInfo(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.isWithdrawn()) {
            throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        }
        return MemberResponse.from(member);
    }

    @Transactional
    public MemberResponse updateMyProfile(Long memberId, UpdateMemberProfileRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.isWithdrawn()) {
            throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        }

        member.updateProfile(
                request.gameNickname(),
                request.phoneNumber(),
                request.refundBankName(),
                request.refundAccountNumber()
        );
        return MemberResponse.from(member);
    }

    @Transactional
    public void withdraw(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        member.withdraw();
        refreshTokenRepository.deleteByMemberId(memberId);
    }
}
