package com.itembay.shop.domain.shop.controller;

import com.itembay.shop.domain.shop.dto.MemberCouponResponse;
import com.itembay.shop.domain.shop.service.CouponService;
import com.itembay.shop.global.common.ApiResponse;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @PostMapping("/{couponEventId}/issue")
    public ResponseEntity<ApiResponse<MemberCouponResponse>> issueCoupon(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @PathVariable Long couponEventId
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(couponService.issueCoupon(principal.memberId(), couponEventId)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<MemberCouponResponse>>> getMyCoupons(
            @AuthenticationPrincipal AuthMemberPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(couponService.getMyCoupons(principal.memberId())));
    }
}
