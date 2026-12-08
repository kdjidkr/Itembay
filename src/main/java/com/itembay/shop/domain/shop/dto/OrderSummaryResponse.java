package com.itembay.shop.domain.shop.dto;

import com.itembay.shop.domain.shop.entity.DeliveryStatus;
import com.itembay.shop.domain.shop.entity.Order;
import com.itembay.shop.domain.shop.entity.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;

public record OrderSummaryResponse(
        Long orderId,
        String orderNo,
        Long productId,
        String productName,
        int quantity,
        long originalAmount,
        long discountAmount,
        long finalAmount,
        OrderStatus status,
        DeliveryStatus deliveryStatus,
        List<OrderItemResponse> items,
        LocalDateTime createdAt
) {
    public static OrderSummaryResponse from(Order order) {
        List<OrderItemResponse> itemList = order.getOrderItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderNo(),
                order.getProduct().getId(),
                order.getProduct().getName(),
                order.getQuantity(),
                order.getOriginalAmount(),
                order.getDiscountAmount(),
                order.getFinalAmount(),
                order.getStatus(),
                order.getDeliveryStatus(),
                itemList,
                order.getCreatedAt()
        );
    }
}
