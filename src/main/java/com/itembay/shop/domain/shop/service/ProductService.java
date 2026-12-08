package com.itembay.shop.domain.shop.service;

import com.itembay.shop.domain.shop.dto.ProductResponse;
import com.itembay.shop.domain.shop.entity.Product;
import com.itembay.shop.domain.shop.entity.ProductStatus;
import com.itembay.shop.domain.shop.repository.ProductRepository;
import com.itembay.shop.global.common.PageResponse;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(
            String category,
            String keyword,
            int page,
            int size
    ) {
        String normalizedCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        String normalizedKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;

        Page<ProductResponse> result = productRepository
                .searchProducts(ProductStatus.ON_SALE, normalizedCategory, normalizedKeyword, PageRequest.of(page, size))
                .map(ProductResponse::from);

        return PageResponse.from(result);
    }

    @Transactional
    public ProductResponse getProductDetail(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
        product.increaseViewCount();
        productRepository.saveAndFlush(product);
        return ProductResponse.from(product);
    }
}
