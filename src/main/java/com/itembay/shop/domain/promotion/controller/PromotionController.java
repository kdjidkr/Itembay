package com.itembay.shop.domain.promotion.controller;

import com.itembay.shop.domain.promotion.dto.CheckInRequest;
import com.itembay.shop.domain.promotion.dto.CheckInResponse;
import com.itembay.shop.domain.promotion.dto.MyPromotionStatusResponse;
import com.itembay.shop.domain.promotion.dto.PromotionBannerResponse;
import com.itembay.shop.domain.promotion.service.PromotionService;
import com.itembay.shop.global.common.ApiResponse;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/promotions")
@RequiredArgsConstructor
public class PromotionController {

    private final PromotionService promotionService;

    @PostMapping("/{promotionId}/check-in")
    public ResponseEntity<ApiResponse<CheckInResponse>> checkIn(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @PathVariable Long promotionId,
            @Valid @RequestBody CheckInRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(promotionService.checkIn(principal.memberId(), promotionId, request)));
    }

    @GetMapping("/{promotionId}/me")
    public ResponseEntity<ApiResponse<MyPromotionStatusResponse>> getMyPromotionStatus(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @PathVariable Long promotionId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                promotionService.getMyAttendances(principal.memberId(), promotionId)
        ));
    }

    @GetMapping("/{promotionId}/banner")
    public ResponseEntity<ApiResponse<PromotionBannerResponse>> getPromotionBanner(
            @PathVariable Long promotionId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(promotionService.getPromotionBanner(promotionId)));
    }
}
