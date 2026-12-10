package com.itembay.shop.domain.member.controller;

import com.itembay.shop.domain.member.dto.MemberResponse;
import com.itembay.shop.domain.member.dto.UpdateMemberProfileRequest;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.service.MemberService;
import com.itembay.shop.global.common.ApiResponse;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MemberResponse>> getMyInfo(
            @AuthenticationPrincipal AuthMemberPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(memberService.getMyInfo(principal.memberId())));
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<MemberResponse>> updateMyInfo(
            @AuthenticationPrincipal AuthMemberPrincipal principal,
            @Valid @RequestBody UpdateMemberProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(memberService.updateMyProfile(principal.memberId(), request)));
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> withdraw(
            @AuthenticationPrincipal AuthMemberPrincipal principal
    ) {
        memberService.withdraw(principal.memberId());
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
