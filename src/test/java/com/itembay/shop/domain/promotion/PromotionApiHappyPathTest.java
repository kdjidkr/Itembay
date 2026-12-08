package com.itembay.shop.domain.promotion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.dto.LoginRequest;
import com.itembay.shop.domain.member.dto.SignupRequest;
import com.itembay.shop.domain.promotion.dto.CheckInRequest;
import com.itembay.shop.domain.promotion.dto.InvalidateAttendanceRequest;
import com.itembay.shop.domain.promotion.entity.PromotionEvent;
import com.itembay.shop.domain.promotion.entity.PromotionStatus;
import com.itembay.shop.domain.promotion.repository.PromotionEventRepository;
import com.itembay.shop.global.security.JwtTokenProvider;
import java.time.LocalDate;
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
class PromotionApiHappyPathTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PromotionEventRepository promotionEventRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("웹 상점 일일 출석 체크 -> 내 출석 현황 -> 실시간 참여 배너 -> 관리자 무효화 흐름이 정상 동작한다")
    void promotionCheckInAndBannerHappyPath() throws Exception {
        PromotionEvent promotion = promotionEventRepository.save(PromotionEvent.builder()
                .title("7일 연속 출석 이벤트")
                .bannerMessage("매일 웹 마일리지 지급!")
                .startDate(LocalDate.now().minusDays(5))
                .endDate(LocalDate.now().plusDays(15))
                .status(PromotionStatus.ACTIVE)
                .build());

        SignupRequest signupReq = new SignupRequest(
                "promo_user@itembay.com", "password123!", "출석왕", "010-3333-4444", null, null
        );
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupReq)))
                .andExpect(status().isCreated());

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("promo_user@itembay.com", "password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String userToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        MvcResult checkInRes = mockMvc.perform(post("/api/v1/promotions/{promotionId}/check-in", promotion.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CheckInRequest("CHAR_ARCHER_01"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.streakDay").value(1))
                .andExpect(jsonPath("$.data.rewardPoint").value(100))
                .andReturn();

        Long attendanceId = objectMapper.readTree(checkInRes.getResponse().getContentAsString())
                .get("data").get("attendanceId").asLong();

        mockMvc.perform(get("/api/v1/promotions/{promotionId}/me", promotion.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentStreakDay").value(1));

        mockMvc.perform(get("/api/v1/promotions/{promotionId}/banner", promotion.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.participantCount").value(1));

        String adminToken = jwtTokenProvider.createAccessToken(99999L, "admin@itembay.com", "ADMIN");
        mockMvc.perform(post("/api/v1/admin/promotions/attendances/{attendanceId}/invalidate", attendanceId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InvalidateAttendanceRequest("비정상 매크로 접근 확인"))))
                .andExpect(status().isOk());
    }
}
