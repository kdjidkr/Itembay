package com.itembay.shop.domain.wallet;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.dto.LoginRequest;
import com.itembay.shop.domain.member.dto.SignupRequest;
import com.itembay.shop.domain.wallet.dto.CashTransferRequest;
import com.itembay.shop.domain.wallet.dto.ChargePaymentRequest;
import com.itembay.shop.domain.wallet.dto.PgWebhookRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalletAndPaymentHappyPathTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("웹 캐시 충전 -> PG 웹훅 수신 -> 캐시 선물하기 -> 거래내역 및 영수증 조회가 정상 동작한다")
    void walletChargeTransferAndReceiptHappyPath() throws Exception {
        Long senderId = signup("wallet_sender@itembay.com", "캐시부자");
        Long receiverId = signup("wallet_receiver@itembay.com", "길드원");
        String senderToken = login("wallet_sender@itembay.com");
        String receiverToken = login("wallet_receiver@itembay.com");

        MvcResult chargeResult = mockMvc.perform(post("/api/v1/payments/charges")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChargePaymentRequest(30_000L, "CARD"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("READY"))
                .andReturn();

        JsonNode chargeData = objectMapper.readTree(chargeResult.getResponse().getContentAsString()).get("data");
        Long paymentId = chargeData.get("paymentId").asLong();
        String merchantUid = chargeData.get("merchantUid").asText();
        String pgTid = chargeData.get("pgTid").asText();

        PgWebhookRequest webhookRequest = new PgWebhookRequest(pgTid, merchantUid, 30_000L, "PAID");
        mockMvc.perform(post("/api/v1/payments/webhooks/pg")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(webhookRequest)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/wallets/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(30_000));

        CashTransferRequest transferRequest = new CashTransferRequest(receiverId, 5_000L, "레이드 수고비");
        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingBalance").value(25_000));

        mockMvc.perform(get("/api/v1/wallets/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + receiverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(5_000));

        mockMvc.perform(get("/api/v1/wallets/me/transactions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        mockMvc.perform(get("/api/v1/payments/{paymentId}/receipt", paymentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.amount").value(30_000));

        org.assertj.core.api.Assertions.assertThat(senderId).isNotEqualTo(receiverId);
    }

    private Long signup(String email, String nickname) throws Exception {
        SignupRequest req = new SignupRequest(email, "password123!", nickname, "010-1111-2222", "우리은행", "1002-123-456");
        MvcResult res = mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("memberId").asLong();
    }

    private String login(String email) throws Exception {
        LoginRequest req = new LoginRequest(email, "password123!");
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("accessToken").asText();
    }
}
