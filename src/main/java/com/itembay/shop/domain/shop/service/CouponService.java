package com.itembay.shop.domain.shop.service;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.shop.dto.MemberCouponResponse;
import com.itembay.shop.domain.shop.entity.CouponEvent;
import com.itembay.shop.domain.shop.entity.MemberCoupon;
import com.itembay.shop.domain.shop.repository.CouponEventRepository;
import com.itembay.shop.domain.shop.repository.MemberCouponRepository;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CouponService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final CouponEventRepository couponEventRepository;
    private final MemberCouponRepository memberCouponRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public MemberCouponResponse issueCoupon(Long memberId, Long couponEventId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        CouponEvent couponEvent = couponEventRepository.findById(couponEventId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COUPON_EVENT_NOT_FOUND));

        LocalDateTime now = LocalDateTime.now(KST);
        if (now.isBefore(couponEvent.getStartAt()) || now.isAfter(couponEvent.getEndAt())) {
            throw new BusinessException(ErrorCode.COUPON_NOT_AVAILABLE);
        }

        if (memberCouponRepository.existsByCouponEventIdAndMemberId(couponEventId, memberId)) {
            throw new BusinessException(ErrorCode.ALREADY_ISSUED_COUPON);
        }

        couponEvent.issueOne();

        MemberCoupon issued = memberCouponRepository.save(new MemberCoupon(
                couponEvent,
                member,
                now,
                now.plusDays(couponEvent.getValidDays())
        ));

        return MemberCouponResponse.from(issued);
    }

    @Transactional(readOnly = true)
    public List<MemberCouponResponse> getMyCoupons(Long memberId) {
        return memberCouponRepository.findAllByMemberIdOrderByIdDesc(memberId).stream()
                .map(MemberCouponResponse::from)
                .toList();
    }
}
