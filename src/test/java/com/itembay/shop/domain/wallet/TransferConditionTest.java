package com.itembay.shop.domain.wallet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.dto.UpdateMemberProfileRequest;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.wallet.dto.CashTransferRequest;
import com.itembay.shop.domain.wallet.entity.Wallet;
import com.itembay.shop.domain.wallet.repository.WalletRepository;
import com.itembay.shop.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class TransferConditionTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private WalletRepository walletRepository;

    private Long senderId;
    private Long withdrawMemberId;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    public void setup() {
        Member sender = Member.builder()
                .email("sender@itembay.com")
                .passwordHash("hased")
                .gameNickname("송금하려는 계정")
                .phoneNumber("010-0000-0000")
                .build();

        Member withdrawnMember = Member.builder()
                .email("deleted_member@itembay.com")
                .passwordHash("hased")
                .gameNickname("탈퇴한 계정")
                .phoneNumber("010-1111-2222")
                .build();

        withdrawnMember.withdraw();
        memberRepository.save(sender);
        memberRepository.save(withdrawnMember);
        walletRepository.save(new Wallet(sender,100_000L));
        walletRepository.save(new Wallet(withdrawnMember));
        senderId = sender.getId();
        withdrawMemberId = withdrawnMember.getId();
    }

    @Test
    @DisplayName("탈퇴한 계정에게 캐시를 송금하면 403 Forbidden을 반환한다.")
    public void transferWithdrawnMember() throws Exception {
        String senderToken = jwtTokenProvider.createAccessToken(senderId, "sender@item.bay", "USER");
        CashTransferRequest transferRequest = new CashTransferRequest(
                withdrawMemberId,
                1000L,
                ""
        );

        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isForbidden());

        assertThat(walletRepository.findByMemberId(senderId).orElseThrow().getBalance())
                .isEqualTo(100_000L);
    }

    @Test
    @DisplayName("자기 자신에게 캐시를 송금하면 400 Bad Request를 반환한다.")
    public void transferByMyself() throws Exception {
        String senderToken = jwtTokenProvider.createAccessToken(senderId, "sender@item.bay", "USER");
        CashTransferRequest transferRequest = new CashTransferRequest(
                senderId,
                1000L,
                ""
        );

        mockMvc.perform(post("/api/v1/wallets/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferRequest)))
                .andExpect(status().isBadRequest());

        assertThat(walletRepository.findByMemberId(senderId).orElseThrow().getBalance())
                .isEqualTo(100_000L);
    }
}
