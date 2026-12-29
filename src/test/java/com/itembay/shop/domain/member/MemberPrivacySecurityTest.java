package com.itembay.shop.domain.member;

import com.itembay.shop.domain.member.dto.*;
import com.itembay.shop.domain.member.service.AuthService;
import com.itembay.shop.domain.member.service.MemberService;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class MemberPrivacySecurityTest {
    @Autowired private AuthService authService;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private MemberService memberService;

    @Test
    @DisplayName("전화번호 및 계좌번호가 암호화 된 상태로 DB에 저장됐는지 확인한다.")
    void checkPhoneNumberRefundAccountNumberEncodedTest() throws Exception{
        SignupResponse saved = authService.signup(new SignupRequest(
                "enc1@itembay.com", "password123!", "테스터1",
                "010-1234-5678", "신한은행", "110-123-456789"
        ));

        entityManager.flush();

        String rawPhone = jdbcTemplate.queryForObject(
                "SELECT phone_number FROM members WHERE id = ?",
                String.class,
                saved.memberId()
        );

        String rawRefundAccountNumber = jdbcTemplate.queryForObject(
                "SELECT refund_account_number FROM members WHERE id = ?",
                String.class,
                saved.memberId()
        );

        assertThat(rawPhone).isNotBlank().isNotEqualTo("010-1234-5678");
        assertThat(rawRefundAccountNumber).isNotBlank().isNotEqualTo("110-123-456789");
    }

    @Test
    @DisplayName("같은 비밀번호라도 해시값이 다르게 저장되는지 확인한다.")
    void checkSamePasswordDifferentHashedTest() throws Exception {
        SignupResponse saved1 = authService.signup(new SignupRequest(
                "enc1@itembay.com", "password123!", "테스터1",
                "010-1234-5678", "신한은행", "110-123-456789"
        ));

        SignupResponse saved2 = authService.signup(new SignupRequest(
                "enc2@itembay.com", "password123!", "테스터2",
                "010-2222-2222", "신한은행", "110-987-654321"
        ));

        entityManager.flush();

        String hashedPassword1 = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM members WHERE id = ?",
                String.class,
                saved1.memberId()
        );

        String hashedPassword2 = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM members WHERE id = ?",
                String.class,
                saved2.memberId()
        );
        assertThat(hashedPassword1).isNotBlank();
        assertThat(hashedPassword2).isNotBlank();
        assertThat(hashedPassword1).isNotEqualTo(hashedPassword2);

        assertThat(hashedPassword1).isNotEqualTo("password123!");


        TokenResponse token = authService.login(new LoginRequest("enc1@itembay.com", "password123!"));
        assertThat(token.accessToken()).isNotBlank();

        assertThatThrownBy(() -> authService.login(new LoginRequest("enc1@itembay.com", "wrong123!")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("멤버 정보 조회 및 수정 시 정상적으로 복호화가 이루어지는지 확인한다.")
    void checkDecodedProperlyTest() throws Exception {
        SignupResponse saved = authService.signup(new SignupRequest(
                "enc1@itembay.com", "password123!", "테스터1",
                "010-1234-5678", "신한은행", "110-123-456789"
        ));

        entityManager.flush();

        entityManager.clear();

        MemberResponse profile = memberService.getMyInfo(saved.memberId());

        assertThat(profile.phoneNumber()).isNotBlank().isEqualTo("010-1234-5678");
        assertThat(profile.refundAccountNumber()).isNotBlank().isEqualTo("110-123-456789");
    }

    @Test
    @DisplayName("환불 계좌를 입력하지 않았을 때, 조회시 NPE가 발생하지 않는지 검증한다..")
    void refundAccountNumberNullPointerExceptionTest() throws Exception {
        SignupResponse saved = authService.signup(new SignupRequest(
                "enc1@itembay.com", "password123!", "테스터1",
                "010-1234-5678", null, null
        ));

        entityManager.flush();
        entityManager.clear();

        MemberResponse profile = memberService.getMyInfo(saved.memberId());

        assertThat(profile.phoneNumber()).isEqualTo("010-1234-5678");
        assertThat(profile.refundAccountNumber()).isNull();
    }
}