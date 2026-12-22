package com.itembay.shop.domain.shop.service;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.shop.dto.OrderDetailResponse;
import com.itembay.shop.domain.shop.dto.OrderSummaryResponse;
import com.itembay.shop.domain.shop.dto.PurchaseOrderRequest;
import com.itembay.shop.domain.shop.entity.MemberCoupon;
import com.itembay.shop.domain.shop.entity.MemberCouponStatus;
import com.itembay.shop.domain.shop.entity.Order;
import com.itembay.shop.domain.shop.entity.PackageItem;
import com.itembay.shop.domain.shop.entity.Product;
import com.itembay.shop.domain.shop.entity.ProductStatus;
import com.itembay.shop.domain.shop.repository.MemberCouponRepository;
import com.itembay.shop.domain.shop.repository.OrderRepository;
import com.itembay.shop.domain.shop.repository.ProductRepository;
import com.itembay.shop.domain.wallet.entity.TransactionType;
import com.itembay.shop.domain.wallet.entity.Wallet;
import com.itembay.shop.domain.wallet.entity.WalletTransaction;
import com.itembay.shop.domain.wallet.repository.WalletRepository;
import com.itembay.shop.domain.wallet.repository.WalletTransactionRepository;
import com.itembay.shop.external.mock.FakeGameMailClient;
import com.itembay.shop.external.mock.FakeGameMailClient.GameMailResponse;
import com.itembay.shop.external.mock.FakeGameMailClient.MailItemPayload;
import com.itembay.shop.global.common.PageResponse;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.itembay.shop.global.security.AuthMemberPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static java.lang.Math.max;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final MemberCouponRepository memberCouponRepository;
    private final MemberRepository memberRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final FakeGameMailClient fakeGameMailClient;

    @Transactional
    public OrderDetailResponse purchase(Long memberId, PurchaseOrderRequest request) {
        Member buyer = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));

        if (product.getStatus() != ProductStatus.ON_SALE) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_ON_SALE);
        }


        long originalAmount = product.getPrice() * request.quantity();
        long discountAmount = 0L;

        if (request.memberCouponId() != null) {
            MemberCoupon memberCoupon = memberCouponRepository.findById(request.memberCouponId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_COUPON_USE));

            LocalDateTime now = LocalDateTime.now(KST);
            if (memberCoupon.getStatus() != MemberCouponStatus.ISSUED || now.isAfter(memberCoupon.getExpiredAt())) {
                throw new BusinessException(ErrorCode.INVALID_COUPON_USE);
            }

            if (!Objects.equals(memberCoupon.getMember().getId(), memberId)) {
                throw new BusinessException(ErrorCode.INVALID_COUPON_USE);
            }

            if (memberCoupon.getCouponEvent().getMinOrderAmount() > originalAmount) {
                throw new BusinessException(ErrorCode.INVALID_COUPON_USE);
            }

            discountAmount = memberCoupon.getCouponEvent().calculateDiscount(originalAmount);
            memberCoupon.markUsed(now);
        }

        product.decreaseStock(request.quantity());
        product.increaseSalesCount(request.quantity());

        long finalAmount = max(originalAmount - discountAmount, 0);

        Wallet wallet = walletRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
        wallet.deductBalance(finalAmount);

        String orderNo = "ORD_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase();

        Order order = Order.builder()
                .orderNo(orderNo)
                .member(buyer)
                .product(product)
                .quantity(request.quantity())
                .originalAmount(originalAmount)
                .discountAmount(discountAmount)
                .finalAmount(finalAmount)
                .gameCharacterId(request.gameCharacterId())
                .build();

        for (PackageItem pkgItem : product.getItems()) {
            order.addOrderItem(
                    pkgItem.getItemCode(),
                    pkgItem.getItemName(),
                    pkgItem.getQuantity() * request.quantity()
            );
        }

        Order savedOrder = orderRepository.save(order);

        walletTransactionRepository.save(WalletTransaction.builder()
                .wallet(wallet)
                .type(TransactionType.PURCHASE)
                .amount(-finalAmount)
                .balanceAfter(wallet.getBalance())
                .description(product.getName() + " x" + request.quantity() + " 구매")
                .referenceId(orderNo)
                .build());

        List<MailItemPayload> mailItems = savedOrder.getOrderItems().stream()
                .map(oi -> new MailItemPayload(oi.getItemCode(), oi.getItemName(), oi.getQuantity()))
                .toList();

        GameMailResponse mailResponse = fakeGameMailClient.sendItemsToMailbox(
                request.gameCharacterId(),
                "[Itembay 웹 상점] " + product.getName() + " 지급 안내",
                mailItems,
                orderNo
        );
        savedOrder.markDelivered(mailResponse.mailReceiptId());

        return OrderDetailResponse.from(savedOrder);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getMyOrders(Long memberId, int page, int size) {
        Page<OrderSummaryResponse> orders = orderRepository
                .findByMemberIdOrderByIdDesc(memberId, PageRequest.of(page, size))
                .map(OrderSummaryResponse::from);
        return PageResponse.from(orders);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(boolean isAdmin, Long memberId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        if (!isAdmin && !order.isOwnedBy(memberId)){
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        return OrderDetailResponse.from(order);
    }
}
