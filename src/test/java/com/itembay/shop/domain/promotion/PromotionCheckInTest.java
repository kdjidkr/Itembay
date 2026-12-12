package com.itembay.shop.domain.promotion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.promotion.dto.CheckInRequest;
import com.itembay.shop.domain.promotion.entity.AttendanceRecord;
import com.itembay.shop.domain.promotion.entity.PromotionEvent;
import com.itembay.shop.domain.promotion.entity.PromotionStatus;
import com.itembay.shop.domain.promotion.repository.AttendanceRecordRepository;
import com.itembay.shop.domain.promotion.repository.PromotionEventRepository;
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

import java.time.LocalDate;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class PromotionCheckInTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PromotionEventRepository promotionEventRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private Clock clock;

    @Autowired
    private AttendanceRecordRepository attendanceRecordRepository;

    private void fixClock(ZonedDateTime kstDateTime) {
        when(clock.instant()).thenReturn(kstDateTime.toInstant());
        when(clock.getZone()).thenReturn(kstDateTime.getZone());
    }

    private Long memberId;
    private Long promotionId;
    private AttendanceRecord streakAttendanceRecord;
    private AttendanceRecord kstAttendanceRecord;

    @BeforeEach
    public void setup() {
        Member member = Member.builder()
                .email("member@itembay.com")
                .passwordHash("hased")
                .gameNickname("테스트 계정")
                .phoneNumber("010-0000-0000")
                .build();

        memberRepository.save(member);

        PromotionEvent promotionEvent = promotionEventRepository.save(PromotionEvent.builder()
                .title("7일 연속 이벤트")
                .bannerMessage("매일 출석 시 마일리지 지급!")
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .status(PromotionStatus.ACTIVE)
                .build());

        this.streakAttendanceRecord = AttendanceRecord.builder()
                .promotion(promotionEvent)
                .member(member)
                .attendanceDate(LocalDate.of(2026, 12, 10))
                .streakDay(7)
                .rewardItemCode("ITEM_WEB_MILEAGE_1000")
                .rewardPoint(1000)
                .build();

        this.kstAttendanceRecord = AttendanceRecord.builder()
                .promotion(promotionEvent)
                .member(member)
                .attendanceDate(LocalDate.of(2026, 12, 10))
                .streakDay(1)
                .rewardItemCode("ITEM_WEB_MILEAGE_100")
                .rewardPoint(100)
                .build();

        this.memberId = member.getId();
        this.promotionId = promotionEvent.getId();
    }


    @Test
    @DisplayName("KST 새벽 1시(UTC 기준 전날)에도 정상적으로 다음 날 출석 체크가 된다")
    void checkInAtEarlyMorningKst() throws Exception {
        fixClock(ZonedDateTime.of(2026, 12, 11, 1, 0, 0, 0, ZoneId.of("Asia/Seoul")));

        attendanceRecordRepository.save(kstAttendanceRecord);

        String token = jwtTokenProvider.createAccessToken(memberId, "member@itembay.com", "USER");
        mockMvc.perform(post("/api/v1/promotions/{promotionId}/check-in", promotionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CheckInRequest("CHAR_TEST_01"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attendanceDate").value("2026-12-11"))
                .andExpect(jsonPath("$.data.streakDay").value(2));
    }

    @Test
    @DisplayName("8일 째 출석 시 1일 차로 출석 체크가 된다")
    void checkIn8streakDay() throws Exception {
        fixClock(ZonedDateTime.of(2026, 12, 11, 12, 0, 0, 0, ZoneId.of("Asia/Seoul")));
        attendanceRecordRepository.save(streakAttendanceRecord);

        String token = jwtTokenProvider.createAccessToken(memberId, "member@itembay.com", "USER");
        mockMvc.perform(post("/api/v1/promotions/{promotionId}/check-in", promotionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CheckInRequest("CHAR_TEST_02"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attendanceDate").value("2026-12-11"))
                .andExpect(jsonPath("$.data.streakDay").value(1));
    }
}