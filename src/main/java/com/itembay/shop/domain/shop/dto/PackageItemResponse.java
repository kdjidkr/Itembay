package com.itembay.shop.domain.shop.dto;

import com.itembay.shop.domain.shop.entity.PackageItem;

public record PackageItemResponse(
        Long id,
        String itemCode,
        String itemName,
        int quantity
) {
    public static PackageItemResponse from(PackageItem item) {
        return new PackageItemResponse(
                item.getId(),
                item.getItemCode(),
                item.getItemName(),
                item.getQuantity()
        );
    }
}
