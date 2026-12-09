package com.itembay.shop.domain.shop;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.entity.MemberRole;
import com.itembay.shop.domain.member.entity.MemberStatus;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.shop.entity.Order;
import com.itembay.shop.domain.shop.entity.Product;
import com.itembay.shop.domain.shop.entity.ProductStatus;
import com.itembay.shop.domain.shop.repository.OrderRepository;
import com.itembay.shop.domain.shop.repository.ProductRepository;
import com.itembay.shop.global.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class OrderDetailAuthorizationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private MemberRepository memberRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;

    private Long ownerMemberId;
    private Long otherMemberId;
    private Long adminId;
    private Long orderId;

    @BeforeEach
    void setup() {
        Member owner = memberRepository.save(Member.builder()
                .email("owner@itembay.com")
                .passwordHash("hashed")
                .gameNickname("주문자")
                .phoneNumber("010-1111-1111")
                .build());

        Member other = memberRepository.save(Member.builder()
                .email("other@itembay.com")
                .passwordHash("hashed")
                .gameNickname("타인")
                .phoneNumber("010-2222-2222")
                .build());

        Member admin = memberRepository.save(Member.builder()
                .email("admin@itembay.com")
                .passwordHash("hashed")
                .gameNickname("운영자")
                .phoneNumber("010-3333-3333")
                .role(MemberRole.ADMIN)
                .build());

        Product product = productRepository.save(Product.builder()
                .name("테스트 패키지")
                .category("STARTER_PACK")
                .price(10_000L)
                .stock(10)
                .status(ProductStatus.ON_SALE)
                .build());

        Order order = orderRepository.save(Order.builder()
                .orderNo("ORD_TEST_0001")
                .member(owner)
                .product(product)
                .quantity(1)
                .originalAmount(10_000L)
                .discountAmount(0L)
                .finalAmount(10_000L)
                .gameCharacterId("CHAR_OWNER")
                .build());

        this.ownerMemberId = owner.getId();
        this.otherMemberId = other.getId();
        this.adminId = admin.getId();
        this.orderId = order.getId();
    }

    @Test
    @DisplayName("타인이 주문 상세를 조회하면 403 Forbidden을 반환한다")
    void otherUserCannotViewOrderDetail() throws Exception {
        String otherToken = jwtTokenProvider.createAccessToken(otherMemberId, "other@itembay.com", "USER");
        mockMvc.perform(get("/api/v1/orders/{orderId}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("자신이 주문 상세를 조회하면 200 OK를 반환한다")
    void ownerUserViewOrderDetail() throws Exception {
        String ownerToken = jwtTokenProvider.createAccessToken(ownerMemberId, "owner@itembay.com", "USER");
        mockMvc.perform(get("/api/v1/orders/{orderId}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("관리자가 주문 상세를 조회하면 200 OK를 반환한다")
    void adminViewOrderDetail() throws Exception {
        String adminToken = jwtTokenProvider.createAccessToken(adminId, "admin@itembay.com", "ADMIN");
        mockMvc.perform(get("/api/v1/orders/{orderId}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}