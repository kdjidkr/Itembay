package com.itembay.shop.global;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.itembay.shop.global.observability.QueryCountHolder;
import com.itembay.shop.global.observability.TraceIdAndSqlCountFilter;
import com.itembay.shop.global.security.AuthMemberPrincipal;
import com.itembay.shop.global.security.JwtTokenProvider;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase1CommonSetupTest {

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("JWT Access/Refresh 토큰 발급 및 클레임 추출이 정상 동작한다")
    void jwtTokenCreateAndParse() {
        String accessToken = jwtTokenProvider.createAccessToken(101L, "player1@itembay.com", "USER");
        String refreshToken = jwtTokenProvider.createRefreshToken(101L, "player1@itembay.com", "USER");

        assertThat(jwtTokenProvider.validateToken(accessToken)).isTrue();
        assertThat(jwtTokenProvider.isAccessToken(accessToken)).isTrue();
        assertThat(jwtTokenProvider.isRefreshToken(refreshToken)).isTrue();

        AuthMemberPrincipal principal = jwtTokenProvider.getPrincipal(accessToken);
        assertThat(principal.memberId()).isEqualTo(101L);
        assertThat(principal.email()).isEqualTo("player1@itembay.com");
        assertThat(principal.role()).isEqualTo("USER");
    }

    @Test
    @DisplayName("Hibernate StatementInspector가 실행된 SQL 쿼리 횟수를 정확히 집계한다")
    void sqlStatementInspectorCountsQueries() {
        QueryCountHolder.start();
        try {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            entityManager.createNativeQuery("SELECT 2").getSingleResult();
            assertThat(QueryCountHolder.getCount()).isEqualTo(2);
        } finally {
            QueryCountHolder.clear();
        }
    }

    @Test
    @DisplayName("보호된 엔드포인트 미인증 호출 시 TraceId 헤더와 401 응답을 반환한다")
    void traceIdFilterAndSecurityEntryPoint() throws Exception {
        mockMvc.perform(get("/api/v1/members/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(TraceIdAndSqlCountFilter.TRACE_ID_HEADER))
                .andExpect(header().string(TraceIdAndSqlCountFilter.SQL_COUNT_HEADER, "0"));
    }
}
