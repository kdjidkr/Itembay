package com.itembay.shop.domain.wallet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.wallet.dto.CashTransferRequest;
import com.itembay.shop.domain.wallet.entity.Wallet;
import com.itembay.shop.domain.wallet.repository.WalletRepository;
import com.itembay.shop.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class TransferAmountValidationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private WalletRepository walletRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private ObjectMapper objectMapper;

    private Long senderId;
    private Long receiverId;

    @BeforeEach
    public void setup() {
        Member sender = Member.builder()
                .email("sender@itembay.com")
                .passwordHash("hased")
                .gameNickname("송금하는 계정")
                .phoneNumber("010-0000-0000")
                .build();

        Member receiver = Member.builder()
                .email("receiver@itembay.com")
                .passwordHash("hased")
                .gameNickname("송금받는 계정")
                .phoneNumber("010-1111-1111")
                .build();

        memberRepository.save(sender);
        memberRepository.save(receiver);
        walletRepository.save(new Wallet(sender,600_000L));
        walletRepository.save(new Wallet(receiver,0L));
        senderId = sender.getId();
        receiverId = receiver.getId();
    }


    @Test
    @DisplayName("1,000원 미만의 금액을 송금하면 400 Bad_Request를 반환한다.")
    public void transferBelowMinAmountFails() throws Exception {
        String senderToken = jwtTokenProvider.createAccessToken(senderId, "sender@item.bay", "USER");
        CashTransferRequest transferRequest = new CashTransferRequest(
                receiverId,
                900L,
                ""
        );

        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("WALLET_004"));
        assertThat(walletRepository.findByMemberId(senderId).orElseThrow().getBalance())
                .isEqualTo(600_000L);
    }

    @Test
    @DisplayName("100원 단위가 아닌 금액을 송금하면 400 Bad_Request를 반환한다.")
    public void transferWithInvalidUnitFails() throws Exception {
        String senderToken = jwtTokenProvider.createAccessToken(senderId, "sender@item.bay", "USER");
        CashTransferRequest transferRequest = new CashTransferRequest(
                receiverId,
                1010L,
                ""
        );

        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("WALLET_004"));
        assertThat(walletRepository.findByMemberId(senderId).orElseThrow().getBalance())
                .isEqualTo(600_000L);
    }

    @Test
    @DisplayName("500,000원 초과의 금액을 송금하면 400 Bad_Request를 반환한다.")
    public void transferAboveMaxAmountFails() throws Exception {
        String senderToken = jwtTokenProvider.createAccessToken(senderId, "sender@item.bay", "USER");
        CashTransferRequest transferRequest = new CashTransferRequest(
                receiverId,
                500100L,
                ""
        );

        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("WALLET_004"));
        assertThat(walletRepository.findByMemberId(senderId).orElseThrow().getBalance())
                .isEqualTo(600_000L);
    }


    @ParameterizedTest
    @ValueSource(longs = {1_000L, 500_000L})
    @DisplayName("최소(1,000원)·최대(500,000원) 경계값 금액 송금은 200 OK로 성공한다")
    void transferAtBoundaryAmountsSucceeds(long amount) throws Exception {
        String senderToken = jwtTokenProvider.createAccessToken(senderId, "sender@item.bay", "USER");
        CashTransferRequest transferRequest = new CashTransferRequest(
                receiverId,
                amount,
                ""
        );

        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        assertThat(walletRepository.findByMemberId(senderId).orElseThrow().getBalance())
                .isEqualTo(600_000L - amount);
        assertThat(walletRepository.findByMemberId(receiverId).orElseThrow().getBalance())
                .isEqualTo(amount);
    }
}
