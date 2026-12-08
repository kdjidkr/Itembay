package com.itembay.shop.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "COMMON_001", "요청 입력값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "COMMON_002", "인증이 필요하거나 유효하지 않은 토큰입니다."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "COMMON_003", "해당 리소스에 대한 접근 권한이 없습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON_004", "요청한 리소스를 찾을 수 없습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON_999", "서버 내부 오류가 발생했습니다."),

    // Member
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "MEMBER_001", "이미 사용 중인 이메일입니다."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "MEMBER_002", "회원 정보를 찾을 수 없습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "MEMBER_003", "이메일 또는 비밀번호가 일치하지 않습니다."),
    WITHDRAWN_MEMBER(HttpStatus.FORBIDDEN, "MEMBER_004", "탈퇴 처리된 계정입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "MEMBER_005", "유효하지 않거나 만료된 리프레시 토큰입니다."),

    // Wallet & Payment
    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "WALLET_001", "지갑 정보를 찾을 수 없습니다."),
    INSUFFICIENT_BALANCE(HttpStatus.BAD_REQUEST, "WALLET_002", "웹 캐시 잔액이 부족합니다."),
    INVALID_CHARGE_AMOUNT(HttpStatus.BAD_REQUEST, "WALLET_003", "유효하지 않은 캐시 충전 금액입니다."),
    INVALID_TRANSFER_REQUEST(HttpStatus.BAD_REQUEST, "WALLET_004", "유효하지 않은 캐시 선물 요청입니다."),
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "PAYMENT_001", "결제 내역을 찾을 수 없습니다."),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "PAYMENT_002", "결제 요청 금액과 승인 금액이 일치하지 않습니다."),
    EXTERNAL_PG_ERROR(HttpStatus.BAD_GATEWAY, "PAYMENT_003", "외부 PG 결제 연동 중 오류가 발생했습니다."),

    // Shop & Order & Coupon
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "SHOP_001", "상품 정보를 찾을 수 없습니다."),
    PRODUCT_NOT_ON_SALE(HttpStatus.BAD_REQUEST, "SHOP_002", "현재 판매 중인 상품이 아닙니다."),
    OUT_OF_STOCK(HttpStatus.CONFLICT, "SHOP_003", "상품의 남은 재고가 부족합니다."),
    COUPON_EVENT_NOT_FOUND(HttpStatus.NOT_FOUND, "COUPON_001", "쿠폰 이벤트를 찾을 수 없습니다."),
    COUPON_EXHAUSTED(HttpStatus.CONFLICT, "COUPON_002", "선착순 쿠폰 준비 수량이 모두 소진되었습니다."),
    ALREADY_ISSUED_COUPON(HttpStatus.CONFLICT, "COUPON_003", "이미 발급받은 쿠폰입니다."),
    COUPON_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "COUPON_004", "현재 발급 가능한 기간이 아닙니다."),
    INVALID_COUPON_USE(HttpStatus.BAD_REQUEST, "COUPON_005", "사용할 수 없는 쿠폰이거나 사용 조건을 충족하지 못했습니다."),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "ORDER_001", "주문 내역을 찾을 수 없습니다."),
    EXTERNAL_GAME_MAIL_ERROR(HttpStatus.BAD_GATEWAY, "ORDER_002", "인게임 우편함 발송 연동 중 오류가 발생했습니다."),

    // Promotion
    PROMOTION_NOT_FOUND(HttpStatus.NOT_FOUND, "PROMO_001", "프로모션 정보를 찾을 수 없습니다."),
    PROMOTION_NOT_ACTIVE(HttpStatus.BAD_REQUEST, "PROMO_002", "진행 중인 프로모션 기간이 아닙니다."),
    ALREADY_CHECKED_IN_TODAY(HttpStatus.CONFLICT, "PROMO_003", "오늘 이미 출석 체크를 완료했습니다."),
    ATTENDANCE_NOT_FOUND(HttpStatus.NOT_FOUND, "PROMO_004", "출석 기록을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
