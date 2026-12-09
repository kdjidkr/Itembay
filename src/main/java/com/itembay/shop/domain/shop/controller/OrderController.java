package com.itembay.shop.domain.shop.controller;

import com.itembay.shop.domain.shop.dto.OrderDetailResponse;
import com.itembay.shop.domain.shop.dto.OrderSummaryResponse;
import com.itembay.shop.domain.shop.dto.PurchaseOrderRequest;
import com.itembay.shop.domain.shop.service.OrderService;
import com.itembay.shop.global.common.ApiResponse;
import com.itembay.shop.global.common.PageResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/purchase")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> purchase(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @Valid @RequestBody PurchaseOrderRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(orderService.purchase(principal.memberId(), request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PageResponse<OrderSummaryResponse>>> getMyOrders(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrders(principal.memberId(), page, size)));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrderDetail(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @PathVariable Long orderId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getOrderDetail(principal.isAdmin(), principal.memberId(), orderId)));
    }
}
