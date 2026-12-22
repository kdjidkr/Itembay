package com.itembay.shop.domain.shop;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.shop.dto.PurchaseOrderRequest;
import com.itembay.shop.domain.shop.entity.*;
import com.itembay.shop.domain.shop.repository.CouponEventRepository;
import com.itembay.shop.domain.shop.repository.MemberCouponRepository;
import com.itembay.shop.domain.shop.repository.OrderRepository;
import com.itembay.shop.domain.shop.repository.ProductRepository;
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

import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class OrderCouponValidationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private MemberRepository memberRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired
    private WalletRepository walletRepository;
    @Autowired
    private CouponEventRepository couponEventRepository;
    @Autowired
    private MemberCouponRepository memberCouponRepository;

    private Long member1Id;
    private Long member2Id;
    private Long productId;
    private Member member1;
    private Member member2;
    private Wallet wallet1;

    @BeforeEach
    public void setup() {
        Member member1 = memberRepository.save(Member.builder()
                .email("member1@itembay.com")
                .passwordHash("hashed")
                .gameNickname("멤버1")
                .phoneNumber("010-1111-1111")
                .build());

        Member member2 = memberRepository.save(Member.builder()
                .email("member2@itembay.com")
                .passwordHash("hashed")
                .gameNickname("멤버2")
                .phoneNumber("010-2222-2222")
                .build());

        Wallet wallet = walletRepository.save(
                 new Wallet(member1, 50_000L)
        );

        Product product = productRepository.save(
                Product.builder()
                        .name("테스트 패키지")
                        .category("STARTER_PACK")
                        .price(10_000L)
                        .stock(10)
                        .status(ProductStatus.ON_SALE)
                        .build());

        this.member1Id = member1.getId();
        this.member2Id = member2.getId();
        this.member1 = member1;
        this.member2 = member2;
        this.productId = product.getId();
        this.wallet1 = wallet;
    }

    private MemberCoupon issueCoupon(Member owner, long discountValue, long minOrderAmount) {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        CouponEvent event = couponEventRepository.save(CouponEvent.builder()
                .title("테스트 쿠폰")
                .discountType(DiscountType.FIXED)
                .discountValue(discountValue)
                .minOrderAmount(minOrderAmount)
                .totalQuantity(100)
                .startAt(now.minusDays(1))
                .endAt(now.plusDays(1))
                .validDays(7)
                .build());
        return memberCouponRepository.save(new MemberCoupon(event, owner, now, now.plusDays(7)));
    }

    @Test
    @DisplayName("타인 소유 쿠폰으로 구매를 시도하여 400 Bad Request를 반환한다")
    void purchaseWithOthersCouponFails() throws Exception {
        String member1Token = jwtTokenProvider.createAccessToken(member1Id, "member1@itembay.com", "USER");
        MemberCoupon coupon = issueCoupon(member2, 1000L, 10_000L);
        PurchaseOrderRequest purchaseOrderRequest = new PurchaseOrderRequest(
                productId,
                1,
                coupon.getId(),
                "CHAR_BUYER_01"
        );
        mockMvc.perform(post("/api/v1/orders/purchase")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + member1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(purchaseOrderRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("최소 주문 금액을 충족하지 못한 채 해당 쿠폰으로 구매를 시도하여 400 Bad Request를 반환한다")
    void minOrderAmountFails() throws Exception {
        String member1Token = jwtTokenProvider.createAccessToken(member1Id, "member1@itembay.com", "USER");
        MemberCoupon coupon = issueCoupon(member1, 1000L, 20_000L);
        PurchaseOrderRequest purchaseOrderRequest = new PurchaseOrderRequest(
                productId,
                1,
                coupon.getId(),
                "CHAR_BUYER_01"
        );
        mockMvc.perform(post("/api/v1/orders/purchase")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + member1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(purchaseOrderRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("할인 금액이 상품 가격보다 큰 정상 쿠폰으로 결제하였을 때 0원이 결제되어 잔액에 변화가 없는지 확인한다.")
    void purchaseWithDiscountExceedingPriceChargesZero() throws Exception {
        String member1Token = jwtTokenProvider.createAccessToken(member1Id, "member1@itembay.com", "USER");
        MemberCoupon coupon = issueCoupon(member1, 20_000L, 10_000L);
        PurchaseOrderRequest purchaseOrderRequest = new PurchaseOrderRequest(
                productId,
                1,
                coupon.getId(),
                "CHAR_BUYER_01"
        );
        mockMvc.perform(post("/api/v1/orders/purchase")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + member1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(purchaseOrderRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.finalAmount").value(0));

        assertThat(wallet1.getBalance()).isEqualTo(50_000L);    }
}
