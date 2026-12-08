package com.itembay.shop.domain.shop.dto;

import com.itembay.shop.domain.shop.entity.DeliveryStatus;
import com.itembay.shop.domain.shop.entity.Order;
import com.itembay.shop.domain.shop.entity.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailResponse(
        Long orderId,
        String orderNo,
        Long buyerMemberId,
        String buyerEmail,
        String gameCharacterId,
        Long productId,
        String productName,
        int quantity,
        long originalAmount,
        long discountAmount,
        long finalAmount,
        OrderStatus status,
        DeliveryStatus deliveryStatus,
        String mailReceiptId,
        List<OrderItemResponse> items,
        LocalDateTime orderedAt
) {
    public static OrderDetailResponse from(Order order) {
        List<OrderItemResponse> itemList = order.getOrderItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderDetailResponse(
                order.getId(),
                order.getOrderNo(),
                order.getMember().getId(),
                order.getMember().getEmail(),
                order.getGameCharacterId(),
                order.getProduct().getId(),
                order.getProduct().getName(),
                order.getQuantity(),
                order.getOriginalAmount(),
                order.getDiscountAmount(),
                order.getFinalAmount(),
                order.getStatus(),
                order.getDeliveryStatus(),
                order.getMailReceiptId(),
                itemList,
                order.getCreatedAt()
        );
    }
}
