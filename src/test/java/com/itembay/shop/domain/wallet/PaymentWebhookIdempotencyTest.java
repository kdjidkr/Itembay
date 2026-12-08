package com.itembay.shop.domain.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import com.itembay.shop.domain.member.dto.SignupRequest;
import com.itembay.shop.domain.member.dto.SignupResponse;
import com.itembay.shop.domain.member.service.AuthService;
import com.itembay.shop.domain.wallet.dto.ChargePaymentRequest;
import com.itembay.shop.domain.wallet.dto.ChargePaymentResponse;
import com.itembay.shop.domain.wallet.dto.PgWebhookRequest;
import com.itembay.shop.domain.wallet.dto.WalletBalanceResponse;
import com.itembay.shop.domain.wallet.service.PaymentService;
import com.itembay.shop.domain.wallet.service.WalletService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class PaymentWebhookIdempotencyTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private WalletService walletService;

    @Test
    @DisplayName("동일 결제 건의 PG 웹훅이 2회 호출되어도 지갑 잔액은 1회만 충전된다")
    void duplicateWebhookCallChargesOnlyOnce() {
        SignupResponse member = authService.signup(new SignupRequest(
                "webhook_tester@itembay.com",
                "password123!",
                "결제테스터",
                "010-5555-6666",
                "하나은행",
                "312-999999-111"
        ));

        ChargePaymentResponse charge = paymentService.requestCharge(
                member.memberId(),
                new ChargePaymentRequest(10_000L, "CARD")
        );

        PgWebhookRequest webhook = new PgWebhookRequest(
                charge.pgTid(),
                charge.merchantUid(),
                10_000L,
                "PAID"
        );

        paymentService.handlePgWebhook(webhook);
        paymentService.handlePgWebhook(webhook);

        WalletBalanceResponse wallet = walletService.getMyWallet(member.memberId());
        assertThat(wallet.balance()).isEqualTo(10_000L);
    }
}
