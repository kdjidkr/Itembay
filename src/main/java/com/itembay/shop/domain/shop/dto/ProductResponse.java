package com.itembay.shop.domain.shop.dto;

import com.itembay.shop.domain.shop.entity.Product;
import com.itembay.shop.domain.shop.entity.ProductStatus;
import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        Long productId,
        String name,
        String category,
        String description,
        long price,
        int stock,
        long viewCount,
        long salesCount,
        ProductStatus status,
        List<PackageItemResponse> items,
        LocalDateTime createdAt
) {
    public static ProductResponse from(Product product) {
        List<PackageItemResponse> packageItems = product.getItems().stream()
                .map(PackageItemResponse::from)
                .toList();

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getViewCount(),
                product.getSalesCount(),
                product.getStatus(),
                packageItems,
                product.getCreatedAt()
        );
    }
}
