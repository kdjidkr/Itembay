package com.itembay.shop.domain.shop.repository;

import com.itembay.shop.domain.shop.entity.MemberCoupon;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberCouponRepository extends JpaRepository<MemberCoupon, Long> {

    boolean existsByCouponEventIdAndMemberId(Long couponEventId, Long memberId);

    List<MemberCoupon> findAllByMemberIdOrderByIdDesc(Long memberId);
}
