package com.itembay.shop.domain.shop.dto;

import com.itembay.shop.domain.shop.entity.OrderItem;

public record OrderItemResponse(
        String itemCode,
        String itemName,
        int quantity
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getItemCode(),
                item.getItemName(),
                item.getQuantity()
        );
    }
}
