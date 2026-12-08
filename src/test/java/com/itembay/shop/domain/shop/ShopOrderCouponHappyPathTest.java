package com.itembay.shop.domain.shop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itembay.shop.domain.member.dto.LoginRequest;
import com.itembay.shop.domain.member.dto.SignupRequest;
import com.itembay.shop.domain.shop.dto.PurchaseOrderRequest;
import com.itembay.shop.domain.shop.entity.CouponEvent;
import com.itembay.shop.domain.shop.entity.DiscountType;
import com.itembay.shop.domain.shop.entity.Product;
import com.itembay.shop.domain.shop.entity.ProductStatus;
import com.itembay.shop.domain.shop.repository.CouponEventRepository;
import com.itembay.shop.domain.shop.repository.ProductRepository;
import com.itembay.shop.domain.wallet.dto.ChargePaymentRequest;
import com.itembay.shop.domain.wallet.dto.PgWebhookRequest;
import com.itembay.shop.external.mock.FakeGameMailClient;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
class ShopOrderCouponHappyPathTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CouponEventRepository couponEventRepository;

    @Autowired
    private FakeGameMailClient fakeGameMailClient;

    @Test
    @DisplayName("패키지 목록/상세 조회 -> 선착순 쿠폰 발급 -> 패키지 구매 및 우편 발송 -> 내 주문 조회가 정상 동작한다")
    void shopCouponAndPurchaseHappyPath() throws Exception {
        fakeGameMailClient.clearSentMails();

        Product product = Product.builder()
                .name("전설 각성 스타터 패키지")
                .category("STARTER_PACK")
                .description("초보자 필수 성장 지원 구성품")
                .price(33_000L)
                .stock(20)
                .status(ProductStatus.ON_SALE)
                .build();
        product.addPackageItem("ITEM_DIA_3000", "다이아 3,000개 상자", 1);
        product.addPackageItem("ITEM_WEAPON_TICKET", "전설 무기 선택권", 1);
        Product savedProduct = productRepository.save(product);

        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
        CouponEvent couponEvent = couponEventRepository.save(CouponEvent.builder()
                .title("스타터 3,000원 할인 쿠폰")
                .discountType(DiscountType.FIXED)
                .discountValue(3_000L)
                .minOrderAmount(10_000L)
                .totalQuantity(50)
                .startAt(now.minusDays(1))
                .endAt(now.plusDays(7))
                .validDays(7)
                .build());

        String accessToken = signupAndCharge("shop_buyer@itembay.com", 50_000L);

        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "전설 각성"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].items.length()").value(2));

        mockMvc.perform(get("/api/v1/products/{productId}", savedProduct.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCount").value(1));

        MvcResult issueResult = mockMvc.perform(post("/api/v1/coupons/{couponEventId}/issue", couponEvent.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ISSUED"))
                .andReturn();

        Long memberCouponId = objectMapper.readTree(issueResult.getResponse().getContentAsString())
                .get("data").get("memberCouponId").asLong();

        PurchaseOrderRequest purchaseRequest = new PurchaseOrderRequest(
                savedProduct.getId(),
                1,
                memberCouponId,
                "CHAR_KNIGHT_77"
        );
        MvcResult purchaseResult = mockMvc.perform(post("/api/v1/orders/purchase")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(purchaseRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.finalAmount").value(30_000))
                .andExpect(jsonPath("$.data.deliveryStatus").value("SENT"))
                .andReturn();

        Long orderId = objectMapper.readTree(purchaseResult.getResponse().getContentAsString())
                .get("data").get("orderId").asLong();

        mockMvc.perform(get("/api/v1/orders/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/v1/orders/{orderId}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gameCharacterId").value("CHAR_KNIGHT_77"));

        assertThat(fakeGameMailClient.getSentMails()).hasSize(1);
    }

    private String signupAndCharge(String email, long amount) throws Exception {
        SignupRequest signupReq = new SignupRequest(
                email, "password123!", "성기사", "010-7777-8888", "토스뱅크", "1000-0000-1234"
        );
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupReq)))
                .andExpect(status().isCreated());

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        MvcResult chargeRes = mockMvc.perform(post("/api/v1/payments/charges")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChargePaymentRequest(amount, "CARD"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode data = objectMapper.readTree(chargeRes.getResponse().getContentAsString()).get("data");

        PgWebhookRequest webhook = new PgWebhookRequest(
                data.get("pgTid").asText(),
                data.get("merchantUid").asText(),
                amount,
                "PAID"
        );
        mockMvc.perform(post("/api/v1/payments/webhooks/pg")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(webhook)))
                .andExpect(status().isOk());

        return token;
    }
}
