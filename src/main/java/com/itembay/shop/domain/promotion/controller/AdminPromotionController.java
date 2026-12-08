package com.itembay.shop.domain.promotion.controller;

import com.itembay.shop.domain.promotion.dto.InvalidateAttendanceRequest;
import com.itembay.shop.domain.promotion.service.PromotionService;
import com.itembay.shop.global.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/promotions")
@RequiredArgsConstructor
public class AdminPromotionController {

    private final PromotionService promotionService;

    @PostMapping("/attendances/{attendanceId}/invalidate")
    public ResponseEntity<ApiResponse<Void>> invalidateAttendance(
            @PathVariable Long attendanceId,
            @Valid @RequestBody InvalidateAttendanceRequest request
    ) {
        promotionService.invalidateAttendance(attendanceId, request);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
