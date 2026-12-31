package com.itembay.shop.domain.wallet;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.entity.MemberRole;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.wallet.entity.Payment;
import com.itembay.shop.domain.wallet.repository.PaymentRepository;

import com.itembay.shop.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class ReceiptAuthorizationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private Long ownerId;
    private Long otherId;
    private Long adminId;
    private Long paymentId;

    @BeforeEach
    public void setup() {
        Member owner = Member.builder()
                .email("owner@itembay.com")
                .passwordHash("hased")
                .gameNickname("주인 계정")
                .phoneNumber("010-1111-1111")
                .build();

        Member other = Member.builder()
                .email("other@itembay.com")
                .passwordHash("hased")
                .gameNickname("타인 계정")
                .phoneNumber("010-2222-2222")
                .build();

        Member admin = Member.builder()
                .email("admin@itembay.com")
                .passwordHash("hased")
                .gameNickname("관리자 계정")
                .phoneNumber("010-3333-3333")
                .role(MemberRole.ADMIN)
                .build();

        Payment ownerPayment = Payment.builder()
                .member(owner)
                .merchantUid("ORD_CHG_TEST_001")
                .amount(10_000L)
                .build();

        ownerPayment.markPaid("PG_TEST_001");

        memberRepository.save(owner);
        memberRepository.save(other);
        memberRepository.save(admin);
        paymentRepository.save(ownerPayment);
        this.ownerId = owner.getId();
        this.otherId = other.getId();
        this.adminId = admin.getId();
        this.paymentId = ownerPayment.getId();
    }

    @Test
    @DisplayName("타인이 영수증 상세를 조회하면 403 Forbidden을 반환한다")
    void otherUserCannotViewReceipt() throws Exception {
        String otherToken = jwtTokenProvider.createAccessToken(otherId, "other@itembay.com", "USER");
        mockMvc.perform(get("/api/v1/payments/{paymentId}/receipt", paymentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("자신의 영수증 상세를 조회하면 200 Success를 반환한다")
    void ownerCanViewSelfReceipt() throws Exception {
        String ownerToken = jwtTokenProvider.createAccessToken(ownerId, "owner@itembay.com", "USER");
        mockMvc.perform(get("/api/v1/payments/{paymentId}/receipt", paymentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("관리자가 일반 유저의 영수증 상세를 조회하면 200 Success를 반환한다")
    void adminCanViewAnyReceipt() throws Exception {
        String adminToken = jwtTokenProvider.createAccessToken(adminId, "admin@itembay.com", "ADMIN");
        mockMvc.perform(get("/api/v1/payments/{paymentId}/receipt", paymentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}