package com.itembay.shop.domain.member;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.dto.UpdateMemberProfileRequest;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class MemberProfileResponseTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private MemberRepository memberRepository;

    private Long memberId;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    public void setup() {
        Member member = memberRepository.save(Member.builder()
                .email("member@itembay.com")
                .passwordHash("hashed")
                .gameNickname("닉네임 예시")
                .phoneNumber("010-1111-1111")
                .refundBankName("신한")
                .refundAccountNumber("111-111-111111")
                .build());

        this.memberId = member.getId();
    }

    @Test
    @DisplayName("내 프로필을 조회하면 개인민감정보가 노출되지 않은 채로 200 OK를 반환한다.")
    void getMemberProfileResponseTest() throws Exception {
        String memberToken = jwtTokenProvider.createAccessToken(memberId, "member@itembay.com", "USER");
        mockMvc.perform(get("/api/v1/members/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.deletedAt").doesNotExist())
                .andExpect(jsonPath("$.data.status").doesNotExist())
                .andExpect(jsonPath("$.data.withdrawn").doesNotExist());
    }

    @Test
    @DisplayName("내 프로필을 수정하면 개인정보가 노출되지 않은 채로 200 OK를 반환한다.")
    void patchMemberProfileReponseTest() throws Exception {
        String memberToken = jwtTokenProvider.createAccessToken(memberId, "member@itembay.com", "USER");
        UpdateMemberProfileRequest updateRequest = new UpdateMemberProfileRequest(
                "변경된닉네임",
                "010-2222-2222",
                "국민은행",
                "123-456-789012"
        );

        mockMvc.perform(patch("/api/v1/members/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phoneNumber").value("010-2222-2222"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.data.deletedAt").doesNotExist())
                .andExpect(jsonPath("$.data.status").doesNotExist())
                .andExpect(jsonPath("$.data.withdrawn").doesNotExist());
    }
}